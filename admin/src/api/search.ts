import { del, get, post, put } from './request'
import type { SearchIndex, SearchResult, Synonym } from './types'

export const fetchSynonyms = () => get<Synonym[]>('/admin/synonyms', {}, { silent: true })
export const createSynonym = (words: string[]) => post('/admin/synonyms', { words })
export const updateSynonym = (id: number, words: string[]) => put(`/admin/synonyms/${id}`, { words })
export const deleteSynonym = (id: number) => del(`/admin/synonyms/${id}`)

export const fetchIndex = () => get<SearchIndex>('/admin/search/index', {}, { silent: true })
export const rebuildIndex = () => post('/admin/search/rebuild')

/** 试搜用的就是用户端的搜索接口，看到的和用户搜到的一样 */
export const trySearch = (q: string) => get<SearchResult>('/search', { q, page: 1, size: 8 }, { silent: true })
