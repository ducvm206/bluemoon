export const roles = { ADMIN: 'Quản trị viên', MANAGER: 'Ban quản lý', RESIDENT: 'Cư dân' }
export type Role = keyof typeof roles
export type CurrentUser = {
  id: string
  fullName: string
  email: string
  role: Role
  status: 'ACTIVE' | 'PENDING' | 'LOCKED'
}
export type User = CurrentUser & {
  phone: string | null
  avatarUrl: string | null
  createdAt: string
  lastLoginAt: string | null
}
export type Tokens = { accessToken: string; refreshToken: string; expiresInSeconds: number }
export type Page<T> = {
  items: T[]
  page: number
  size: number
  totalPages: number
  totalElements: number
}
export type Building = {
  id: string
  name: string
  address: string
  description: string | null
  managerName: string | null
  managerId: string | null
}
export type Apartment = {
  id: string
  buildingName: string
  buildingId: string
  apartmentNumber: string
  areaSqm: number | null
  floorNumber: number | null
  status: 'OCCUPIED' | 'AVAILABLE' | 'MAINTENANCE'
  description: string | null
}
export type Residency = {
  linkId?: string
  apartmentId: string
  apartmentNumber: string
  buildingId: string
  startDate: string
  endDate: string | null
  primary: boolean
  relationship: string
}
export type Resident = {
  id: string
  userId: string | null
  fullName: string
  phone: string | null
  email: string | null
  identityNumber: string | null
  dateOfBirth: string | null
  emergencyContactName: string | null
  emergencyContactPhone: string | null
  apartments: Residency[]
}
export type Notice = {
  id: string
  title: string
  message: string
  type: string
  read: boolean
  createdAt: string
}
