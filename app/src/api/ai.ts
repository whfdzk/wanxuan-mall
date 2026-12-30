import { get, post } from './request'
import type { AiMode, GuideAnswer, ReviewSummary } from '@/types/ai'

export const fetchAiStatus = () => get<{ mode: AiMode; model: string }>('/ai/status')

export const askGuide = (text: string) => post<GuideAnswer>('/ai/guide', { text })

export const fetchReviewSummary = (productId: number) => get<ReviewSummary>(`/ai/review-summary/${productId}`)
