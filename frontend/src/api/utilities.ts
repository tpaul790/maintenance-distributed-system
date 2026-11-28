import axios from 'axios';
import { api } from './client';

export interface UtilityHealth {
  status: string;
  service: string;
}

export interface UtilityApartmentDto {
  id: string;
  scaraId: string;
  scaraDenumire: string;
  numarApartament: string;
  suprafataUtila: number;
  numarPersoane: number;
  userId: string | null;
  tenantEmail: string | null;
}

export interface IndexLogDto {
  id: string;
  apartmentId: string;
  scaraId: string;
  scaraDenumire: string;
  numarApartament: string;
  userId: string | null;
  tenantEmail: string | null;
  indexApaRece: number;
  indexApaCalda: number;
  dataTransmisiei: string;
}

export interface IndexLogRequest {
  apartmentId: string;
  indexApaRece: number;
  indexApaCalda: number;
  dataTransmisiei: string;
}

export interface BillDto {
  id: string;
  apartmentId: string;
  scaraId: string;
  scaraDenumire: string;
  numarApartament: string;
  userId: string | null;
  tenantEmail: string | null;
  valoareTotala: number;
  lunaFacturare: string;
  month: string;
  statusTrimisa: boolean;
}

export interface CalculateBillsRequest {
  month: string;
  pretApaRece: number;
  pretApaCalda: number;
  taxaPersoana: number;
  taxaSuprafata: number;
  recalculateDrafts: boolean;
}

export interface CalculateBillsResponse {
  month: string;
  created: number;
  updated: number;
  skipped: number;
  missingReadings: number;
  bills: BillDto[];
}

export interface PublishBillsResponse {
  month: string;
  published: number;
  bills: BillDto[];
}

export async function getUtilityHealth(): Promise<UtilityHealth> {
  const { data } = await api.get<UtilityHealth>('/api/utilities/health');
  return data;
}

export async function listUtilityApartments(): Promise<UtilityApartmentDto[]> {
  const { data } = await api.get<UtilityApartmentDto[]>('/api/utilities/apartments');
  return data;
}

export async function listIndexLogs(filters?: {
  apartmentId?: string;
  month?: string;
}): Promise<IndexLogDto[]> {
  const params: Record<string, string> = {};
  if (filters?.apartmentId) params.apartmentId = filters.apartmentId;
  if (filters?.month) params.month = filters.month;
  const { data } = await api.get<IndexLogDto[]>('/api/utilities/index-logs', { params });
  return data;
}

export async function createIndexLog(payload: IndexLogRequest): Promise<IndexLogDto> {
  const { data } = await api.post<IndexLogDto>('/api/utilities/index-logs', payload);
  return data;
}

export async function updateIndexLog(id: string, payload: IndexLogRequest): Promise<IndexLogDto> {
  const { data } = await api.put<IndexLogDto>(`/api/utilities/index-logs/${id}`, payload);
  return data;
}

export async function deleteIndexLog(id: string): Promise<void> {
  await api.delete(`/api/utilities/index-logs/${id}`);
}

export async function listBills(filters?: {
  apartmentId?: string;
  month?: string;
  statusTrimisa?: string;
}): Promise<BillDto[]> {
  const params: Record<string, string> = {};
  if (filters?.apartmentId) params.apartmentId = filters.apartmentId;
  if (filters?.month) params.month = filters.month;
  if (filters?.statusTrimisa === 'true' || filters?.statusTrimisa === 'false') {
    params.statusTrimisa = filters.statusTrimisa;
  }
  const { data } = await api.get<BillDto[]>('/api/utilities/bills', { params });
  return data;
}

export async function calculateBills(payload: CalculateBillsRequest): Promise<CalculateBillsResponse> {
  const { data } = await api.post<CalculateBillsResponse>('/api/utilities/bills/calculate', payload);
  return data;
}

export async function publishMonthBills(month: string): Promise<PublishBillsResponse> {
  const { data } = await api.post<PublishBillsResponse>('/api/utilities/bills/publish', { month });
  return data;
}

export async function publishBill(id: string): Promise<BillDto> {
  const { data } = await api.patch<BillDto>(`/api/utilities/bills/${id}/publish`);
  return data;
}

export async function deleteBill(id: string): Promise<void> {
  await api.delete(`/api/utilities/bills/${id}`);
}

export async function downloadBill(id: string, fallbackFilename: string): Promise<void> {
  const response = await api.get<Blob>(`/api/utilities/bills/${id}/download`, {
    responseType: 'blob',
  });
  const disposition = response.headers['content-disposition'];
  let filename = fallbackFilename;
  if (typeof disposition === 'string') {
    const match = /filename\*?=(?:UTF-8''|")?([^";\n]+)"?/i.exec(disposition);
    if (match?.[1]) {
      filename = decodeURIComponent(match[1]);
    }
  }
  const url = URL.createObjectURL(response.data);
  const link = document.createElement('a');
  link.href = url;
  link.download = filename;
  document.body.appendChild(link);
  link.click();
  link.remove();
  URL.revokeObjectURL(url);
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
