import { del, get, post, put } from './http'
import type {
  AuthPayload,
  Dimension,
  DimensionPayload,
  ExportPayload,
  GoalDetail,
  GoalPayload,
  GoalSummary,
  Measure,
  MeasureMutation,
  MeasurePayload,
  Review,
  ReviewPayload,
  User,
} from '../types'

export const api = {
  register: (payload: AuthPayload) => post<User>('/auth/register', payload),
  login: (payload: AuthPayload) => post<User>('/auth/login', payload),
  logout: () => post<void>('/auth/logout'),
  me: () => get<User>('/auth/me'),

  listDimensions: () => get<Dimension[]>('/dimensions'),
  getDimension: (id: number) => get<Dimension>(`/dimensions/${id}`),
  createDimension: (payload: DimensionPayload) =>
    post<Dimension>('/dimensions', payload),
  updateDimension: (id: number, payload: DimensionPayload) =>
    put<Dimension>(`/dimensions/${id}`, payload),
  deleteDimension: (id: number) =>
    del<{ deletedGoals: number; deletedMeasures: number; deletedReviews: number }>(
      `/dimensions/${id}`,
    ),

  listGoals: (dimensionId: number) =>
    get<GoalSummary[]>(`/dimensions/${dimensionId}/goals`),
  getGoal: (id: number) => get<GoalDetail>(`/goals/${id}`),
  createGoal: (payload: GoalPayload) => post<GoalSummary>('/goals', payload),
  updateGoal: (id: number, payload: GoalPayload) =>
    put<GoalSummary>(`/goals/${id}`, payload),
  deleteGoal: (id: number) =>
    del<{ deletedMeasures: number; deletedReviews: number }>(`/goals/${id}`),

  createMeasure: (goalId: number, payload: MeasurePayload) =>
    post<Measure>(`/goals/${goalId}/measures`, payload),
  updateMeasure: (id: number, payload: MeasurePayload) =>
    put<Measure>(`/measures/${id}`, payload),
  deleteMeasure: (id: number) => del(`/measures/${id}`),
  incrementMeasure: (id: number) =>
    post<MeasureMutation>(`/measures/${id}/increment`),
  decrementMeasure: (id: number) =>
    post<MeasureMutation>(`/measures/${id}/decrement`),

  createReview: (goalId: number, payload: ReviewPayload) =>
    post<Review>(`/goals/${goalId}/reviews`, payload),
  updateReview: (id: number, payload: ReviewPayload) =>
    put<Review>(`/reviews/${id}`, payload),
  deleteReview: (id: number) => del(`/reviews/${id}`),

  exportAll: () => get<ExportPayload>('/export'),
  importAll: (payload: ExportPayload) =>
    post<{ dimensions: number; goals: number; measures: number; reviews: number }>(
      '/import',
      payload,
    ),
}
