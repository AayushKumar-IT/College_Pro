import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface College {
  id: number;
  name: string;
  code: string;
  address: string;
  email: string;
  phone: string;
}

export interface Department {
  id: number;
  name: string;
  code: string;
  collegeId: number;
}

@Injectable({
  providedIn: 'root'
})
export class CollegeService {

  private apiUrl = 'http://localhost:9192/api/colleges';

  constructor(private http: HttpClient) {}

  getColleges(): Observable<College[]> {
    return this.http.get<College[]>(this.apiUrl);
  }

  getCollege(id: number): Observable<any> {
    return this.http.get<any>(`${this.apiUrl}/${id}`);
  }

  getDepartments(collegeId: number): Observable<Department[]> {
    return this.http.get<Department[]>(
      `${this.apiUrl}/${collegeId}/departments`
    );
  }

  createCollege(college: College): Observable<any> {
    return this.http.post<any>(this.apiUrl, college);
  }

  createDepartment(department: Department): Observable<any> {
    return this.http.post<any>(
      `${this.apiUrl}/departments`,
      department
    );
  }
}