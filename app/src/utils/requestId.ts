/** 生成一个不会重复的随机串 */
export function newRequestId(): string {
  const random = () => Math.random().toString(36).slice(2, 10)
  return `${Date.now().toString(36)}-${random()}${random()}`
}

/**
 * 一次“提交”对应一个请求号。
 *
 * 为什么要这样：点了提交，网断了，其实后端可能已经收到、单也下好了。
 * 重试时带同一个请求号，后端认出是同一次，就不会给你再下一单。
 * 但如果内容改了（换了地址、换了券），那是新的一次，得换新号。
 */
export function createSubmitKey() {
  let id = ''
  let lastContent = ''
  return {
    get(content: unknown): string {
      const text = JSON.stringify(content)
      if (!id || text !== lastContent) {
        id = newRequestId()
        lastContent = text
      }
      return id
    },
    /** 后端已经给了明确结果，下次点就是新的一次提交 */
    done() {
      id = ''
    },
  }
}
