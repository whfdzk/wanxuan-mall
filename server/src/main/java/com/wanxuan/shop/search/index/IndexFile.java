package com.wanxuan.shop.search.index;

import com.wanxuan.shop.search.text.Dictionary;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 索引存成文件、再读回来。就是把几个数组按顺序写下去，读的时候按同样的顺序读。
 * 词典也一起存：索引是用哪本词典切的词，搜索时就得用同一本，不然切出来的词对不上。
 */
public final class IndexFile {
    /** 文件头尾各写一个记号：头不对说明不是我们的文件或格式改过，尾不对说明没写完 */
    private static final int HEAD = 0x47534902;
    private static final int TAIL = 0x454E4421;
    private static final int BUFFER = 1 << 16;

    private IndexFile() {
    }

    /** 只存合并好的那一段。之后又改过的商品，下次启动时照 updated_at 从数据库补 */
    public static void save(Snapshot s, Path file) throws IOException {
        Files.createDirectories(file.toAbsolutePath().getParent());
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(temp), BUFFER))) {
            out.writeInt(HEAD);
            writeMeta(out, s.meta());
            writeStrings(out, s.dictionary().allWords());
            writeStrings(out, s.dictionary().allNouns());
            writeStrings(out, s.brands().names());
            writeSuggestions(out, s.suggestions());
            writeColumns(out, s.main().columns());
            writePostings(out, s.main().postings());
            out.writeInt(TAIL);
        }
        // 先写临时文件再改名：写到一半断电，坏的只是临时文件，原来那份还在
        Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    public static Snapshot load(Path file) throws IOException {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(file), BUFFER))) {
            if (in.readInt() != HEAD) throw new IOException("不是这个版本的索引文件");
            Meta meta = readMeta(in);
            Dictionary dictionary = Dictionary.of(readStrings(in), readStrings(in));
            Brands brands = Brands.of(readStrings(in));
            Suggestions suggestions = readSuggestions(in);
            Columns columns = readColumns(in);
            Map<String, Posting> postings = readPostings(in);
            if (in.readInt() != TAIL) throw new IOException("索引文件不完整");
            return Snapshot.fresh(dictionary, brands, suggestions, meta, new Segment(postings, columns));
        }
    }

    private static void writeMeta(DataOutputStream out, Meta meta) throws IOException {
        out.writeLong(meta.stamp().rows());
        out.writeUTF(meta.stamp().lastUpdate().toString());
        out.writeLong(meta.stamp().maxId());
        out.writeLong(meta.buildMs());
        out.writeUTF(meta.builtAt().toString());
    }

    private static Meta readMeta(DataInputStream in) throws IOException {
        Meta.Stamp stamp = new Meta.Stamp(in.readLong(), LocalDateTime.parse(in.readUTF()), in.readLong());
        return new Meta(stamp, in.readLong(), LocalDateTime.parse(in.readUTF()));
    }

    private static void writeStrings(DataOutputStream out, List<String> list) throws IOException {
        out.writeInt(list.size());
        for (String s : list) out.writeUTF(s);
    }

    private static List<String> readStrings(DataInputStream in) throws IOException {
        int n = in.readInt();
        List<String> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) list.add(in.readUTF());
        return list;
    }

    private static void writeSuggestions(DataOutputStream out, Suggestions suggestions) throws IOException {
        out.writeInt(suggestions.items().size());
        for (Suggestions.Item item : suggestions.items()) {
            out.writeUTF(item.text());
            out.writeInt(item.count());
        }
    }

    private static Suggestions readSuggestions(DataInputStream in) throws IOException {
        int n = in.readInt();
        List<Suggestions.Item> items = new ArrayList<>(n);
        for (int i = 0; i < n; i++) items.add(new Suggestions.Item(in.readUTF(), in.readInt()));
        return new Suggestions(items);
    }

    private static void writeColumns(DataOutputStream out, Columns c) throws IOException {
        out.writeInt(c.size());
        for (int i = 0; i < c.size(); i++) {
            out.writeLong(c.ids()[i]);
            out.writeInt(c.categories()[i]);
            out.writeInt(c.brands()[i]);
            out.writeShort(c.colors()[i]);
            out.writeInt(c.prices()[i]);
            out.writeInt(c.sales()[i]);
            out.writeByte(c.titleWords()[i]);
        }
    }

    private static Columns readColumns(DataInputStream in) throws IOException {
        Columns c = Columns.ofSize(in.readInt());
        for (int i = 0; i < c.size(); i++) {
            c.ids()[i] = in.readLong();
            c.categories()[i] = in.readInt();
            c.brands()[i] = in.readInt();
            c.colors()[i] = in.readShort();
            c.prices()[i] = in.readInt();
            c.sales()[i] = in.readInt();
            c.titleWords()[i] = in.readByte();
        }
        return c;
    }

    private static void writePostings(DataOutputStream out, Map<String, Posting> postings) throws IOException {
        out.writeInt(postings.size());
        for (var e : postings.entrySet()) {
            out.writeUTF(e.getKey());
            out.writeInt(e.getValue().size());
            for (int doc : e.getValue().docs()) out.writeInt(doc);
            out.write(e.getValue().fields());
        }
    }

    private static Map<String, Posting> readPostings(DataInputStream in) throws IOException {
        int n = in.readInt();
        Map<String, Posting> postings = new HashMap<>(n * 2);
        for (int i = 0; i < n; i++) {
            String word = in.readUTF();
            int[] docs = new int[in.readInt()];
            for (int j = 0; j < docs.length; j++) docs[j] = in.readInt();
            byte[] fields = new byte[docs.length];
            in.readFully(fields);
            postings.put(word, new Posting(docs, fields));
        }
        return postings;
    }
}
