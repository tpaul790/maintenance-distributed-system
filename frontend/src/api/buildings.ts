import axios from 'axios';
import { api } from './client';
import { Person } from './users';

export interface BuildingOverview {
  id: string;
  address: string;
}

export interface Entrance {
  id: string;
  name: string;
}

export interface Tenant extends Person {
  id: string;
}

export interface Apartment {
  id: string;
  entranceId: string;
  number: string;
  usableArea: number;
  occupants: number;
  tenant: Tenant | null;
}

export type AssignmentStatus = 'ASSIGNED' | 'UNASSIGNED' | 'ANY';

export interface ApartmentOverview {
  id: string;
  number: string;
  usableArea: number;
  occupants: number;
  entrance: Entrance;
  tenant: Tenant | null;
}

export interface ApartmentInput {
  number: string;
  usableArea: number;
  occupants: number;
}

export async function getBuildingOverview(): Promise<BuildingOverview> {
  return (await api.get<BuildingOverview>('/api/tenants/buildings/overview')).data;
}

export async function updateBuildingAddress(address: string): Promise<BuildingOverview> {
  return (await api.put<BuildingOverview>('/api/tenants/buildings/overview', { address })).data;
}

export async function listEntrances(): Promise<Entrance[]> {
  return (await api.get<Entrance[]>('/api/tenants/buildings/entrances')).data;
}

export async function createEntrance(name: string): Promise<Entrance> {
  return (await api.post<Entrance>('/api/tenants/buildings/entrances', { name })).data;
}

export async function renameEntrance(id: string, name: string): Promise<Entrance> {
  return (await api.put<Entrance>(`/api/tenants/buildings/entrances/${id}`, { name })).data;
}

export async function deleteEntrance(id: string): Promise<void> {
  await api.delete(`/api/tenants/buildings/entrances/${id}`);
}

export async function listApartments(
  entranceId: string,
  assignmentStatus: AssignmentStatus = 'ANY',
): Promise<Apartment[]> {
  return (await api.get<Apartment[]>('/api/tenants/apartments', { params: { entranceId, assignmentStatus } })).data;
}

export async function createApartment(entranceId: string, input: ApartmentInput): Promise<Apartment> {
  return (await api.post<Apartment>('/api/tenants/apartments', { entranceId, ...input })).data;
}

export async function updateApartment(id: string, input: ApartmentInput): Promise<Apartment> {
  return (await api.put<Apartment>(`/api/tenants/apartments/${id}`, input)).data;
}

export async function deleteApartment(id: string): Promise<void> {
  await api.delete(`/api/tenants/apartments/${id}`);
}

export async function getApartmentOverview(id: string): Promise<ApartmentOverview> {
  return (await api.get<ApartmentOverview>(`/api/tenants/apartments/${id}`)).data;
}

export async function assignTenant(apartmentId: string, email: string): Promise<Apartment> {
  return (await api.put<Apartment>(`/api/tenants/apartments/${apartmentId}/tenant`, { email })).data;
}

export async function removeTenant(apartmentId: string): Promise<Apartment> {
  return (await api.delete<Apartment>(`/api/tenants/apartments/${apartmentId}/tenant`)).data;
}

export function errorStatus(err: unknown): number | undefined {
  return axios.isAxiosError(err) ? err.response?.status : undefined;
}

export function errorMessage(err: unknown, fallback: string): string {
  if (axios.isAxiosError(err)) {
    if (!err.response) return 'Cannot reach the API gateway.';
    const message = err.response.data?.message;
    if (typeof message === 'string' && message) return message;
  }
  return fallback;
}
