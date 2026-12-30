import { del, get, post, put } from './request'
import type { Address, AddressForm, LoginResult, User } from '@/types/user'

export const login = (phone: string, password: string) => post<LoginResult>('/auth/login', { phone, password })

export const register = (phone: string, password: string, nickname: string) =>
  post<LoginResult>('/auth/register', { phone, password, nickname })

export const fetchMe = () => get<User>('/auth/me')

export const logout = () => post<null>('/auth/logout')

export const fetchAddresses = () => get<Address[]>('/addresses')

/** 有编号就是改，没编号就是新增 */
export const saveAddress = (form: AddressForm, id?: number) =>
  id ? put<unknown>(`/addresses/${id}`, { ...form }) : post<unknown>('/addresses', { ...form })

export const removeAddress = (id: number) => del<null>(`/addresses/${id}`)
