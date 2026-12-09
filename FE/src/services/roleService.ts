import apiClient from '@/lib/axios';
import { BackendResponseObject } from './authService';

export const roleService = {
  getAllRoles: (): Promise<unknown[]> =>
    apiClient.get('/roles'),

  getAllPermissions: (): Promise<unknown[]> =>
    apiClient.get('/roles/admin/permissions'),

  createRole: (payload: { name: string; description?: string }): Promise<BackendResponseObject<unknown>> =>
    apiClient.post('/roles/admin/create', payload),

  updateRolePermissions: (
    roleId: number | string,
    permissionIds: number[]
  ): Promise<BackendResponseObject<unknown>> =>
    apiClient.put(`/roles/admin/${roleId}/permissions`, permissionIds),

  assignRolesToUser: (
    userId: number | string,
    roleIds: number[]
  ): Promise<BackendResponseObject<unknown>> =>
    apiClient.put(`/roles/admin/users/${userId}/roles`, roleIds),
};
