export interface User {
  id?: number;
  email: string;
  firstName: string;
  lastName: string;
  role: 'STUDENT' | 'COLLEGE_ADMIN' | 'SUPER_ADMIN';
  collegeId?: number;
  departmentId?: number;
  isActive?: boolean;
  createdAt?: string;
}

export interface AuthRequest {
  email: string;
  password: string;
}

export interface RegisterRequest {
  email: string;
  password: string;
  firstName: string;
  lastName: string;
  role: string;
  collegeId?: number;
  departmentId?: number;
}

export interface AuthResponse {
  token: string;
  user: User;
}
