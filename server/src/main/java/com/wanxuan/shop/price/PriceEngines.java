package com.wanxuan.shop.price;

import com.wanxuan.shop.config.AppProps;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 按配置拿出当前用的那一版 */
@Component
public class PriceEngines {
    private final AppProps props;
    private final Map<Integer, PriceEngine> byVersion;

    public PriceEngines(AppProps props, List<PriceEngine> all) {
        this.props = props;
        this.byVersion = all.stream().collect(Collectors.toMap(PriceEngine::version, Function.identity()));
    }

    public PriceEngine current() {
        return byVersion.get(props.getPrice().getVersion());
    }
}
