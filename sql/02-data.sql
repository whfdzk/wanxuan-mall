-- 账号、同义词、活动、优惠券。类目和商品由后端第一次启动时照 demo/catalog.txt 造出来。
-- 密码是 123456 和 admin123 用 BCrypt 算出来的结果

INSERT INTO user (id, phone, password_hash, nickname, role) VALUES
(1, '13800000001', '$2a$10$do0jC8/4SHy23.fvujdaqe9D0VXtqGdGVC/mTh2qv/M7ePN65GPFG', '林一', 'USER'),
(2, '13800000002', '$2a$10$do0jC8/4SHy23.fvujdaqe9D0VXtqGdGVC/mTh2qv/M7ePN65GPFG', '周小满', 'USER'),
(3, '13800000003', '$2a$10$do0jC8/4SHy23.fvujdaqe9D0VXtqGdGVC/mTh2qv/M7ePN65GPFG', '陈北', 'USER'),
(9, '13900000001', '$2a$10$IUaTtAMmRIBXI0yNPBgit.jMOPTHZHl7tcNpm3B1ltE2I37ua8oge', '摊主', 'ADMIN');

INSERT INTO address (user_id, name, phone, detail, is_default) VALUES
(1, '林一', '13800000001', '杭州市 临水路 18 号 3 幢 501', 1),
(1, '林一', '13800000001', '杭州市 学院街 66 号 前台代收', 0),
(2, '周小满', '13800000002', '成都市 梧桐巷 9 号 2 单元 804', 1),
(3, '陈北', '13800000003', '沈阳市 长亭街 120 号', 1);

-- 同义词：第一个是标准叫法。搜其中任何一个，都能找到写了其他几个的商品
INSERT INTO synonym (words) VALUES
('连衣裙,裙子,长裙,碎花裙,吊带裙'), ('T恤,短袖,体恤,tee'), ('衬衫,衬衣'), ('卫衣,连帽衫,套头衫'),
('牛仔裤,直筒裤,阔腿裤'), ('羽绒服,羽绒外套,棉服'), ('运动鞋,跑鞋,跑步鞋,球鞋,板鞋,休闲鞋'), ('靴子,短靴,马丁靴,切尔西靴'),
('双肩包,背包,书包,电脑包'), ('手提包,托特包,单肩包,包包'), ('帽子,棒球帽,渔夫帽,鸭舌帽'),
('耳机,耳麦,蓝牙耳机,无线耳机'), ('充电宝,移动电源'), ('音箱,音响,小音箱'), ('手机壳,保护壳,手机套'),
('电风扇,风扇,落地扇,循环扇'), ('加湿器,增湿器'), ('电水壶,热水壶,烧水壶,电热水壶'), ('吹风机,电吹风,风筒'),
('台灯,护眼灯,学习灯,床头灯'), ('抱枕,靠垫,靠枕,腰枕'), ('四件套,床上用品,床单被套,被套,床单'), ('毛巾,洗脸巾,浴巾,面巾'),
('收纳盒,收纳箱,储物盒,整理箱'), ('地毯,地垫'), ('保温杯,水杯,保温壶'), ('炒锅,不粘锅,平底锅,煎锅'), ('碗,饭碗,汤碗,餐具'),
('马克杯,咖啡杯,陶瓷杯'), ('砧板,切菜板,菜板,案板'), ('坚果,干果'), ('饼干,曲奇'), ('口红,唇膏,唇釉'),
('洗面奶,洁面乳,洁面'), ('防晒霜,防晒乳,防晒喷雾,防晒'), ('积木,拼装玩具'), ('毛绒玩具,玩偶,公仔,布娃娃'),
('绘本,图画书,故事书,儿童书'), ('婴儿推车,婴儿车,童车,手推车'), ('瑜伽垫,健身垫,运动垫'), ('帐篷,天幕'),
('红色,酒红,砖红,大红'), ('粉色,藕粉,粉红'), ('黄色,姜黄'), ('绿色,墨绿,薄荷绿'), ('蓝色,藏青,天蓝'), ('紫色,香芋紫'),
('棕色,卡其,咖色'), ('白色,米白'), ('灰色,浅灰'), ('女士,女,女款,女生'), ('男士,男,男款,男生'),
('降噪,主动降噪'), ('静音,低噪音,安静'), ('保暖,暖和,加绒'), ('大容量,能装'), ('夏季,夏天,夏装'), ('冬季,冬天,冬装'), ('春季,春天'), ('秋季,秋天');

-- 一级类目编号：1 服饰 2 鞋包 3 数码 4 家电 5 家居 6 厨具 7 食品 8 美妆 9 玩具 10 运动
INSERT INTO promotion (id, name, type, scope_type, scope_ids, rule, start_at, end_at) VALUES
(1, '服饰换季', 'DISCOUNT', 'CATEGORY', '1', '{"rate":85}', NOW() - INTERVAL 3 DAY, NOW() + INTERVAL 60 DAY),
(2, '厨房焕新', 'DISCOUNT', 'CATEGORY', '6', '{"rate":90}', NOW() - INTERVAL 3 DAY, NOW() + INTERVAL 60 DAY),
(3, '全场满减', 'FULL_CUT', 'ALL', '', '[{"full":30000,"cut":4000},{"full":60000,"cut":9000}]', NOW() - INTERVAL 3 DAY, NOW() + INTERVAL 60 DAY),
(4, '零食囤货', 'FULL_CUT', 'CATEGORY', '7', '[{"full":9900,"cut":2000}]', NOW() - INTERVAL 3 DAY, NOW() + INTERVAL 60 DAY);

INSERT INTO coupon (id, name, type, threshold, cut, rate, max_cut, scope_type, scope_ids, total, per_user, start_at, end_at) VALUES
(1, '新人见面礼', 'CUT', 0, 500, 100, 0, 'ALL', '', 100000, 1, NOW() - INTERVAL 3 DAY, NOW() + INTERVAL 60 DAY),
(2, '全场券', 'CUT', 20000, 2000, 100, 0, 'ALL', '', 50000, 2, NOW() - INTERVAL 3 DAY, NOW() + INTERVAL 60 DAY),
(3, '数码九折券', 'RATE', 10000, 0, 90, 6000, 'CATEGORY', '3', 20000, 1, NOW() - INTERVAL 3 DAY, NOW() + INTERVAL 60 DAY),
(4, '家居券', 'CUT', 15000, 3000, 100, 0, 'CATEGORY', '4,5', 20000, 1, NOW() - INTERVAL 3 DAY, NOW() + INTERVAL 60 DAY),
(5, '大额券', 'CUT', 50000, 6000, 100, 0, 'ALL', '', 100, 1, NOW() - INTERVAL 3 DAY, NOW() + INTERVAL 30 DAY);

INSERT INTO user_coupon (coupon_id, user_id, seq) VALUES (1, 1, 1), (2, 1, 1), (3, 1, 1), (1, 2, 1), (2, 2, 1);
-- 上面直接写进了用户手里，没走领券接口，领走多少张要自己补上
UPDATE coupon c SET c.claimed = (SELECT COUNT(*) FROM user_coupon u WHERE u.coupon_id = c.id);
