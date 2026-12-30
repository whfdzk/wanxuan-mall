-- 万选 建表脚本。能重复执行：表已经在就跳过。
-- 金额一律用“分”存整数；时间一律东八区。

CREATE TABLE IF NOT EXISTS user (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  phone         VARCHAR(20)  NOT NULL,
  password_hash VARCHAR(100) NOT NULL,
  nickname      VARCHAR(40)  NOT NULL,
  role          VARCHAR(10)  NOT NULL DEFAULT 'USER' COMMENT 'USER 用户 / ADMIN 管理员',
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_phone (phone)
) COMMENT '用户';

CREATE TABLE IF NOT EXISTS address (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id    BIGINT       NOT NULL,
  name       VARCHAR(20)  NOT NULL,
  phone      VARCHAR(20)  NOT NULL,
  detail     VARCHAR(120) NOT NULL,
  is_default TINYINT      NOT NULL DEFAULT 0,
  KEY idx_user (user_id)
) COMMENT '收货地址';

-- ---------------- 商品 ----------------

CREATE TABLE IF NOT EXISTS category (
  id        BIGINT AUTO_INCREMENT PRIMARY KEY,
  parent_id BIGINT      NOT NULL DEFAULT 0 COMMENT '0 是一级类目，只有两级',
  name      VARCHAR(20) NOT NULL,
  art       VARCHAR(20) NOT NULL COMMENT '画图用的代号，前端按它画商品图',
  sort      INT         NOT NULL DEFAULT 0,
  UNIQUE KEY uk_name (parent_id, name)
) COMMENT '类目';

-- 一件衣服不管有几种颜色、几个码，在这张表里都只有一行
CREATE TABLE IF NOT EXISTS product (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  category_id  BIGINT       NOT NULL COMMENT '二级类目',
  brand        VARCHAR(20)  NOT NULL COMMENT '品牌，都是编的',
  title        VARCHAR(80)  NOT NULL,
  subtitle     VARCHAR(120) NOT NULL,
  colors       VARCHAR(100) NOT NULL DEFAULT '' COMMENT '有哪些颜色，逗号隔开，如 酒红,黑色',
  attrs        VARCHAR(300) NOT NULL DEFAULT '{}' COMMENT '属性 JSON，如 {"材质":"棉","季节":"夏季"}',
  spec_names   VARCHAR(60)  NOT NULL DEFAULT '' COMMENT '有哪几种规格，逗号隔开，如 颜色,尺码；没有规格就是空的',
  min_price    INT          NOT NULL COMMENT '最便宜的规格多少钱，列表上显示',
  sales        INT          NOT NULL DEFAULT 0,
  score        DECIMAL(2,1) NOT NULL DEFAULT 5.0,
  review_count INT          NOT NULL DEFAULT 0,
  status       VARCHAR(4)   NOT NULL DEFAULT 'ON' COMMENT 'ON 上架 / OFF 下架',
  created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at   DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  KEY idx_category (category_id, status, sales),
  KEY idx_sales (status, sales),
  KEY idx_updated (updated_at)
) COMMENT '商品';

-- 真正能买的东西：红色 M 码。价格和库存都挂在这里
CREATE TABLE IF NOT EXISTS sku (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  product_id BIGINT      NOT NULL,
  spec_text  VARCHAR(60) NOT NULL COMMENT '各规格的值按顺序用 / 连起来，如 酒红/M；没有规格写 默认',
  color      VARCHAR(10) NOT NULL DEFAULT '',
  price      INT         NOT NULL,
  stock      INT         NOT NULL,
  sold       INT         NOT NULL DEFAULT 0,
  status     VARCHAR(4)  NOT NULL DEFAULT 'ON' COMMENT 'ON / OFF；规格删掉时只改成 OFF，老订单还要用',
  UNIQUE KEY uk_spec (product_id, spec_text),
  CONSTRAINT ck_stock CHECK (stock >= -1000000)
) COMMENT '规格';

CREATE TABLE IF NOT EXISTS stock_log (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  sku_id     BIGINT      NOT NULL,
  delta      INT         NOT NULL COMMENT '加了多少，减是负数',
  reason     VARCHAR(20) NOT NULL COMMENT '下单 / 关单 / 退款 / 秒杀划走 / 秒杀还回 / 人工调整',
  ref_no     VARCHAR(40) NOT NULL DEFAULT '' COMMENT '哪个订单或哪场活动',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  KEY idx_sku (sku_id, id)
) COMMENT '库存流水，每次变动都记一笔';

CREATE TABLE IF NOT EXISTS review (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  product_id BIGINT       NOT NULL,
  nickname   VARCHAR(20)  NOT NULL,
  score      INT          NOT NULL COMMENT '1 到 5 星',
  content    VARCHAR(300) NOT NULL,
  spec_text  VARCHAR(60)  NOT NULL DEFAULT '',
  created_at DATETIME     NOT NULL,
  KEY idx_product (product_id, score, id)
) COMMENT '评价';

-- ---------------- 搜索 ----------------

CREATE TABLE IF NOT EXISTS synonym (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  words      VARCHAR(200) NOT NULL COMMENT '逗号隔开，第一个是标准叫法，如 连衣裙,裙子,长裙',
  updated_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) COMMENT '同义词';

-- ---------------- 购物车和优惠 ----------------

CREATE TABLE IF NOT EXISTS cart_item (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id    BIGINT   NOT NULL,
  sku_id     BIGINT   NOT NULL,
  quantity   INT      NOT NULL,
  checked    TINYINT  NOT NULL DEFAULT 1,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_user_sku (user_id, sku_id)
) COMMENT '购物车';

-- 活动：自动生效，不用领
CREATE TABLE IF NOT EXISTS promotion (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  name       VARCHAR(30)  NOT NULL,
  type       VARCHAR(12)  NOT NULL COMMENT 'DISCOUNT 单品打折 / FULL_CUT 满减',
  scope_type VARCHAR(10)  NOT NULL COMMENT 'ALL 全场 / CATEGORY 某些类目 / PRODUCT 某些商品',
  scope_ids  VARCHAR(500) NOT NULL DEFAULT '' COMMENT '类目或商品的 id，逗号隔开；写一级类目就包含它下面所有的',
  rule       VARCHAR(200) NOT NULL COMMENT '打折：{"rate":85} 表示八五折；满减：[{"full":30000,"cut":4000}]，可以有几档',
  start_at   DATETIME     NOT NULL,
  end_at     DATETIME     NOT NULL,
  status     VARCHAR(4)   NOT NULL DEFAULT 'ON',
  KEY idx_time (status, end_at)
) COMMENT '活动';

CREATE TABLE IF NOT EXISTS coupon (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  name        VARCHAR(30)  NOT NULL,
  type        VARCHAR(8)   NOT NULL COMMENT 'CUT 减多少钱 / RATE 打几折',
  threshold   INT          NOT NULL DEFAULT 0 COMMENT '满多少能用，0 是无门槛',
  cut         INT          NOT NULL DEFAULT 0 COMMENT 'CUT 用：减多少分',
  rate        INT          NOT NULL DEFAULT 100 COMMENT 'RATE 用：90 就是九折',
  max_cut     INT          NOT NULL DEFAULT 0 COMMENT 'RATE 用：最多减多少分，0 不封顶',
  scope_type  VARCHAR(10)  NOT NULL COMMENT 'ALL / CATEGORY / PRODUCT',
  scope_ids   VARCHAR(500) NOT NULL DEFAULT '',
  total       INT          NOT NULL COMMENT '一共发多少张',
  claimed     INT          NOT NULL DEFAULT 0,
  per_user    INT          NOT NULL DEFAULT 1 COMMENT '每人限领几张',
  start_at    DATETIME     NOT NULL,
  end_at      DATETIME     NOT NULL,
  status      VARCHAR(4)   NOT NULL DEFAULT 'ON'
) COMMENT '优惠券';

CREATE TABLE IF NOT EXISTS user_coupon (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  coupon_id  BIGINT      NOT NULL,
  user_id    BIGINT      NOT NULL,
  seq        INT         NOT NULL COMMENT '这个人领的第几张，和唯一索引一起挡住连点多领',
  status     VARCHAR(8)  NOT NULL DEFAULT 'UNUSED' COMMENT 'UNUSED 没用 / USED 用在订单上了；订单关掉会变回来',
  order_id   BIGINT      NULL,
  created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_user_coupon (user_id, coupon_id, seq)
) COMMENT '用户领到的券';

-- ---------------- 订单 ----------------

CREATE TABLE IF NOT EXISTS orders (
  id             BIGINT AUTO_INCREMENT PRIMARY KEY,
  order_no       VARCHAR(32)  NOT NULL,
  request_id     VARCHAR(64)  NOT NULL COMMENT '前端生成，同一次点击只会有一单',
  user_id        BIGINT       NOT NULL,
  type           VARCHAR(8)   NOT NULL DEFAULT 'NORMAL' COMMENT 'NORMAL 普通 / SECKILL 秒杀',
  status         VARCHAR(10)  NOT NULL COMMENT 'UNPAID 待付款 / PAID 待发货 / SHIPPED 待收货 / DONE 已完成 / CLOSED 已关闭 / REFUNDED 全退了',
  origin_amount  INT          NOT NULL COMMENT '商品原价加起来',
  discount       INT          NOT NULL COMMENT '一共优惠多少',
  pay_amount     INT          NOT NULL COMMENT '要付多少',
  refunded       INT          NOT NULL DEFAULT 0 COMMENT '已经退了多少',
  user_coupon_id BIGINT       NULL,
  receiver       VARCHAR(200) NOT NULL COMMENT '收货信息抄一份，以后改地址不影响',
  remark         VARCHAR(100) NOT NULL DEFAULT '',
  close_reason   VARCHAR(60)  NULL,
  expire_at      DATETIME(3)  NOT NULL,
  created_at     DATETIME(3)  NOT NULL,
  paid_at        DATETIME(3)  NULL,
  shipped_at     DATETIME(3)  NULL,
  done_at        DATETIME(3)  NULL,
  closed_at      DATETIME(3)  NULL,
  UNIQUE KEY uk_order_no (order_no),
  UNIQUE KEY uk_request (request_id),
  KEY idx_user (user_id, id),
  KEY idx_status_expire (status, expire_at),
  KEY idx_created (created_at)
) COMMENT '订单';

CREATE TABLE IF NOT EXISTS order_item (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  order_id     BIGINT      NOT NULL,
  product_id   BIGINT      NOT NULL,
  sku_id       BIGINT      NOT NULL,
  title        VARCHAR(80) NOT NULL COMMENT '下单那一刻的标题、规格、单价，以后怎么改都不影响这一单',
  spec_text    VARCHAR(60) NOT NULL,
  color        VARCHAR(10) NOT NULL DEFAULT '',
  art          VARCHAR(20) NOT NULL,
  price        INT         NOT NULL,
  quantity     INT         NOT NULL,
  origin       INT         NOT NULL COMMENT '单价 × 数量',
  discounts    VARCHAR(500) NOT NULL DEFAULT '[]' COMMENT '每种优惠分到这一行多少，JSON：[{"rule":"满300减40","amount":2286}]',
  pay_amount   INT         NOT NULL COMMENT '分摊完以后这一行实付多少',
  refunded_qty INT         NOT NULL DEFAULT 0,
  refunded     INT         NOT NULL DEFAULT 0,
  KEY idx_order (order_id),
  KEY idx_product (product_id)
) COMMENT '订单里的一行';

CREATE TABLE IF NOT EXISTS order_log (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  order_id    BIGINT       NOT NULL,
  from_status VARCHAR(10)  NOT NULL,
  to_status   VARCHAR(10)  NOT NULL,
  note        VARCHAR(100) NOT NULL DEFAULT '',
  created_at  DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  KEY idx_order (order_id, id)
) COMMENT '订单状态怎么走过来的';

CREATE TABLE IF NOT EXISTS payment (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  pay_no     VARCHAR(32)  NOT NULL,
  order_id   BIGINT       NOT NULL,
  user_id    BIGINT       NOT NULL,
  subject    VARCHAR(100) NOT NULL,
  amount     INT          NOT NULL,
  refunded   INT          NOT NULL DEFAULT 0,
  status     VARCHAR(10)  NOT NULL COMMENT 'CREATED 待付 / SUCCESS 已付 / REFUNDED 全退了',
  channel_no VARCHAR(40)  NULL COMMENT '模拟渠道的流水号',
  note       VARCHAR(100) NULL,
  created_at DATETIME(3)  NOT NULL,
  paid_at    DATETIME(3)  NULL,
  UNIQUE KEY uk_pay_no (pay_no),
  KEY idx_order (order_id)
) COMMENT '支付单，渠道是模拟的';

-- 一次退款一行，金额能和订单、支付单对上
CREATE TABLE IF NOT EXISTS refund (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  refund_no  VARCHAR(32)  NOT NULL,
  order_id   BIGINT       NOT NULL,
  amount     INT          NOT NULL,
  detail     VARCHAR(500) NOT NULL COMMENT 'JSON：[{"orderItemId":1,"quantity":1,"amount":2714}]',
  operator   VARCHAR(20)  NOT NULL COMMENT '用户 / 管理员',
  created_at DATETIME(3)  NOT NULL,
  UNIQUE KEY uk_refund_no (refund_no),
  KEY idx_order (order_id)
) COMMENT '退款单';

-- ---------------- 秒杀 ----------------

CREATE TABLE IF NOT EXISTS seckill_event (
  id       BIGINT AUTO_INCREMENT PRIMARY KEY,
  name     VARCHAR(30) NOT NULL,
  start_at DATETIME    NOT NULL,
  end_at   DATETIME    NOT NULL,
  settled  TINYINT     NOT NULL DEFAULT 0 COMMENT '结束后把没卖完的还给普通库存，还过了是 1',
  KEY idx_time (end_at)
) COMMENT '秒杀场次';

CREATE TABLE IF NOT EXISTS seckill_item (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  event_id    BIGINT NOT NULL,
  product_id  BIGINT NOT NULL,
  sku_id      BIGINT NOT NULL,
  price       INT    NOT NULL COMMENT '秒杀价',
  total       INT    NOT NULL COMMENT '拿出来多少件，建场次时从普通库存里划走',
  stock       INT    NOT NULL COMMENT '还剩几件，这个数说了算',
  KEY idx_event (event_id)
) COMMENT '秒杀商品，每人限一件';

-- 谁抢到了哪件。唯一索引保证一个人一件，关单后这行会删掉，他能再抢
CREATE TABLE IF NOT EXISTS seckill_record (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  item_id    BIGINT      NOT NULL,
  user_id    BIGINT      NOT NULL,
  order_id   BIGINT      NOT NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  UNIQUE KEY uk_item_user (item_id, user_id),
  KEY idx_order (order_id)
) COMMENT '秒杀记录';
