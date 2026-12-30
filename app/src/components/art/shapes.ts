// 几个最基本的图形，拼成一段 SVG 文字。画布统一是 200×200。
// 全部用扁平色块，不用 id、渐变、滤镜：一页有几十张图，带 id 的写法会互相串。

export const box = (x: number, y: number, w: number, h: number, r: number, fill: string) =>
  `<rect x="${x}" y="${y}" width="${w}" height="${h}" rx="${r}" fill="${fill}"/>`

export const dot = (x: number, y: number, r: number, fill: string) => `<circle cx="${x}" cy="${y}" r="${r}" fill="${fill}"/>`

export const oval = (x: number, y: number, rx: number, ry: number, fill: string) =>
  `<ellipse cx="${x}" cy="${y}" rx="${rx}" ry="${ry}" fill="${fill}"/>`

/** 一块填满颜色的形状，d 是路径 */
export const area = (d: string, fill: string) => `<path d="${d}" fill="${fill}"/>`

/** 一条线 */
export const line = (d: string, color: string, width: number) =>
  `<path d="${d}" fill="none" stroke="${color}" stroke-width="${width}" stroke-linecap="round" stroke-linejoin="round"/>`

/** 角是圆的色块：同色描一圈边，直来直去的路径就不会显得太尖 */
export const soft = (d: string, fill: string, round = 6) =>
  `<path d="${d}" fill="${fill}" stroke="${fill}" stroke-width="${round}" stroke-linejoin="round"/>`

/** 绕某个点转一个角度 */
export const turn = (angle: number, x: number, y: number, content: string) =>
  `<g transform="rotate(${angle} ${x} ${y})">${content}</g>`

/** 地上的影子 */
export const floor = (x: number, y: number, rx: number, color: string) => oval(x, y, rx, 6, color)
