import { get, put } from './request'
import type { ModuleKey, ModuleVersion, VersionNo } from './types'

export const fetchVersions = () => get<ModuleVersion[]>('/admin/versions', {}, { silent: true })

export const setVersion = (module: ModuleKey, version: VersionNo) => put('/admin/versions', { module, version })
