import { del, get, post, put } from './request'
import type { Category, CategorySave } from './types'

export const fetchCategories = () => get<Category[]>('/admin/categories', {}, { silent: true })

export const createCategory = (data: CategorySave) => post('/admin/categories', data)

export const updateCategory = (id: number, data: CategorySave) => put(`/admin/categories/${id}`, data)

export const deleteCategory = (id: number) => del(`/admin/categories/${id}`)
