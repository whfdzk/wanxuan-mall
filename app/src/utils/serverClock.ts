// 和服务器对表。
//
// 秒杀几点开始，要以服务器的时间为准。手机时间快了一分钟，倒计时就会提前归零，
// 用户点了却抢不了。所以记住“服务器比手机快多少毫秒”，用的时候加上去。

let offset = 0

export function syncClock(serverTime: number) {
  // 服务器给的时间只精确到秒，平均会少半秒，补回来
  const next = serverTime + 500 - Date.now()
  // 每次请求快慢不同，算出来的差值会来回抖。差得不多就不改，免得倒计时忽快忽慢
  if (Math.abs(next - offset) > 1200) offset = next
}

/** 服务器现在的时间戳 */
export function serverNow(): number {
  return Date.now() + offset
}
