export interface User {
  id: number
  phone: string
  nickname: string
  role: string
}

export interface LoginResult {
  token: string
  user: User
}

/** 新增、修改地址时提交的内容 */
export interface AddressForm {
  name: string
  phone: string
  detail: string
  isDefault: boolean
}

export interface Address extends AddressForm {
  id: number
}
