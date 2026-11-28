import { api } from './client';

export interface UtilityHealth {
  status: string;
  service: string;
}

export interface UtilityApartmentResponse {
  id: string;
  scaraId: string;
  scaraDenumire: string;
  numarApartament: string;
  suprafataUtila: number;
  numarPersoane: number;
  userId: string | null;
  tenantEmail: string | null;
}

export interface IndexLogResponse {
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

export interface BillResponse {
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
  createdCount: number;
  updatedCount: number;
  skippedPublishedCount: number;
  missingIndexApartmentCount: number;
  bills: BillResponse[];
}

export interface PublishBillsResponse {
  month: string;
  publishedCount: number;
  bills: BillResponse[];
}

export async function getUtilityHealth(): Promise<UtilityHealth> {
  const { data } = await api.get<UtilityHealth>('/api/utilities/health');
  return data;
}

export async function listUtilityApartments(): Promise<UtilityApartmentResponse[]> {
  const { data } = await api.get<UtilityApartmentResponse[]>('/api/utilities/apartments');
  return data;
}

export async function listIndexLogs(filters?: {
  apartmentId?: string;
  month?: string;
}): Promise<IndexLogResponse[]> {
  const params: Record<string, string> = {};
  if (filters?.apartmentId) params.apartmentId = filters.apartmentId;
  if (filters?.month) params.month = filters.month;
  const { data } = await api.get<IndexLogResponse[]>('/api/utilities/index-logs', { params });
  return data;
}

export async function createIndexLog(payload: IndexLogRequest): Promise<IndexLogResponse> {
  const { data } = await api.post<IndexLogResponse>('/api/utilities/index-logs', payload);
  return data;
}

export async function updateIndexLog(id: string, payload: IndexLogRequest): Promise<IndexLogResponse> {
  const { data } = await api.put<IndexLogResponse>(`/api/utilities/index-logs/${id}`, payload);
  return data;
}

export async function deleteIndexLog(id: string): Promise<void> {
  await api.delete(`/api/utilities/index-logs/${id}`);
}

export async function listBills(filters?: {
  apartmentId?: string;
  month?: string;
  statusTrimisa?: string;
}): Promise<BillResponse[]> {
  const params: Record<string, string> = {};
  if (filters?.apartmentId) params.apartmentId = filters.apartmentId;
  if (filters?.month) params.month = filters.month;
  if (filters?.statusTrimisa === 'true' || filters?.statusTrimisa === 'false') {
    params.statusTrimisa = filters.statusTrimisa;
  }
  const { data } = await api.get<BillResponse[]>('/api/utilities/bills', { params });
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

export async function publishBill(id: string): Promise<BillResponse> {
  const { data } = await api.patch<BillResponse>(`/api/utilities/bills/${id}/publish`);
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
