import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface AuthToken {
  id: number;
  token: string;
  purpose: string;
  userId: number | null;
  createdBy: number;
  createdAt: string;
  expiresAt: string;
  usedAt: string | null;
  status: string;
}

@Injectable({
  providedIn: 'root'
})
export class TokenService {
  private apiUrl = 'http://localhost:9192/api/admin/tokens';

  constructor(private http: HttpClient) {}

  generateToken(purpose: string, expiryHours: number = 24): Observable<any> {
    return this.http.post(this.apiUrl, { purpose, expiryHours });
  }

  getTokens(): Observable<AuthToken[]> {
    return this.http.get<AuthToken[]>(this.apiUrl);
  }

  revokeToken(id: number): Observable<any> {
    return this.http.delete(`${this.apiUrl}/${id}`);
  }

  getTokenStatus(id: number): Observable<any> {
    return this.http.get(`${this.apiUrl}/${id}/status`);
  }
}