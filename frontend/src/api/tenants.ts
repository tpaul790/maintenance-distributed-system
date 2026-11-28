import axios from 'axios';
import { api } from './client';

export interface TenantHealth {
  status: string;
  service: string;
}

export interface ScaraResponse {
  id: string;
  denumire: string;
  apartmentCount: number;
}

export interface ScaraRequest {
  denumire: string;
}

export interface ApartmentResponse {
  id: string;
  scaraId: string;
  scaraDenumire: string;
  numarApartament: string;
  suprafataUtila: number;
  numarPersoane: number;
  userId: string | null;
  tenantEmail: string | null;
}

export interface ApartmentRequest {
  scaraId: string;
  numarApartament: string;
  suprafataUtila: number;
  numarPersoane: number;
  userId: string | null;
}

export interface ApartmentSummary {
  id: string;
  scaraId: string;
  scaraDenumire: string;
  numarApartament: string;
  suprafataUtila: number;
  numarPersoane: number;
}

export interface TenantResponse {
  id: string;
  email: string;
  role: string;
  apartments: ApartmentSummary[];
}

export interface CreateTenantRequest {
  email: string;
  password: string;
}

export interface UpdateTenantRequest {
  email: string;
  password: string | null;
}

export async function getTenantHealth(): Promise<TenantHealth> {
  const { data } = await api.get<TenantHealth>('/api/tenants/health');
  return data;
}

export async function listScari(): Promise<ScaraResponse[]> {
  const { data } = await api.get<ScaraResponse[]>('/api/tenants/scari');
  return data;
}

export async function createScara(payload: ScaraRequest): Promise<ScaraResponse> {
  const { data } = await api.post<ScaraResponse>('/api/tenants/scari', payload);
  return data;
}

export async function updateScara(id: string, payload: ScaraRequest): Promise<ScaraResponse> {
  const { data } = await api.put<ScaraResponse>(`/api/tenants/scari/${id}`, payload);
  return data;
}

export async function deleteScara(id: string): Promise<void> {
  await api.delete(`/api/tenants/scari/${id}`);
}

export async function listApartments(filters?: {
  scaraId?: string;
  userId?: string;
}): Promise<ApartmentResponse[]> {
  const params: Record<string, string> = {};
  if (filters?.scaraId) params.scaraId = filters.scaraId;
  if (filters?.userId) params.userId = filters.userId;
  const { data } = await api.get<ApartmentResponse[]>('/api/tenants/apartments', { params });
  return data;
}

export async function createApartment(payload: ApartmentRequest): Promise<ApartmentResponse> {
  const { data } = await api.post<ApartmentResponse>('/api/tenants/apartments', payload);
  return data;
}

export async function updateApartment(id: string, payload: ApartmentRequest): Promise<ApartmentResponse> {
  const { data } = await api.put<ApartmentResponse>(`/api/tenants/apartments/${id}`, payload);
  return data;
}

export async function assignApartmentTenant(id: string, userId: string | null): Promise<ApartmentResponse> {
  const { data } = await api.patch<ApartmentResponse>(`/api/tenants/apartments/${id}/tenant`, { userId });
  return data;
}

export async function deleteApartment(id: string): Promise<void> {
  await api.delete(`/api/tenants/apartments/${id}`);
}

export async function listTenants(): Promise<TenantResponse[]> {
  const { data } = await api.get<TenantResponse[]>('/api/tenants');
  return data;
}

export async function createTenant(payload: CreateTenantRequest): Promise<TenantResponse> {
  const { data } = await api.post<TenantResponse>('/api/tenants', payload);
  return data;
}

export async function updateTenant(id: string, payload: UpdateTenantRequest): Promise<TenantResponse> {
  const { data } = await api.put<TenantResponse>(`/api/tenants/${id}`, payload);
  return data;
}

export async function deleteTenant(id: string): Promise<void> {
  await api.delete(`/api/tenants/${id}`);
}

export function extractApiError(err: unknown): { status?: number; message: string } {
  if (axios.isAxiosError(err)) {
    const status = err.response?.status;
    const data = err.response?.data;
    if (data && typeof data === 'object' && 'message' in data && typeof data.message === 'string') {
      return { status, message: data.message };
    }
    if (status) {
      return { status, message: `Request failed with HTTP ${status}.` };
    }
    return { message: 'Cannot reach the API gateway.' };
  }
  return { message: 'Unexpected error occurred.' };
}
