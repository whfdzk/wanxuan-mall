import { get, post } from './request'
import type { LoginResult, User } from './types'

export const login = (phone: string, password: string) =>
  post<LoginResult>('/auth/login', { phone, password }, { silent: true })

export const fetchMe = () => get<User>('/auth/me', {}, { silent: true })

export const logout = () => post('/auth/logout', undefined, { silent: true })
