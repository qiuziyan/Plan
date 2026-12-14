export interface User {
  id: number
  username: string
}

export interface AuthPayload {
  username: string
  password: string
}

export interface Dimension {
  id: number
  name: string
  description: string | null
  color: string
  goalCount: number
  activeGoalCount: number
  avgProgress: number
  lastReviewDate: string | null
}

export interface GoalSummary {
  id: number
  dimensionId: number
  title: string
  description: string | null
  startDate: string
  endDate: string
  closed: boolean
  progress: number
  status: GoalStatus
  statusText: string
  daysLeft: number
  measureCount: number
  achievedMeasureCount: number
}

export type GoalStatus = 'completed' | 'overdue' | 'not_started' | 'in_progress'

export interface Measure {
  id: number
  goalId: number
  content: string
  unit: string
  targetCount: number
  completedCount: number
  sortOrder: number
  progress: number
  finished: boolean
}

export interface Review {
  id: number
  goalId: number
  content: string
  adjustment: string | null
  reviewDate: string | null
  status: 'pending' | 'done'
  statusText: string
}

export interface GoalDetail {
  id: number
  dimensionId: number
  dimensionName: string
  title: string
  description: string | null
  startDate: string
  endDate: string
  closed: boolean
  progress: number
  status: GoalStatus
  statusText: string
  daysLeft: number
  measures: Measure[]
  reviews: Review[]
}

export interface MeasureMutation {
  measure: Measure
  goalProgress: number
  goalStatus: GoalStatus
  goalStatusText: string
}

export interface DimensionPayload {
  name: string
  description: string | null
  color: string
}

export interface GoalPayload {
  dimensionId?: number
  title?: string
  description?: string | null
  startDate?: string
  endDate?: string
  closed?: boolean
}

export interface MeasurePayload {
  content?: string
  unit?: string
  targetCount?: number
  completedCount?: number
}

export interface ReviewPayload {
  content?: string
  adjustment?: string | null
  reviewDate?: string | null
  status?: 'pending' | 'done'
}

export interface ExportPayload {
  version: number
  exportedAt: string
  dimensions: unknown[]
}
