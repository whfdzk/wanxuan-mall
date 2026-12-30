import { get } from './request'
import type { Dashboard } from './types'

export const fetchDashboard = () => get<Dashboard>('/admin/dashboard', {}, { silent: true })
