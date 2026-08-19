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
  collegeId: number|null;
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

  getDepartments(collegeId?: number | string | null): Observable<Department[]> {
    if (collegeId && !isNaN(Number(collegeId))) {
      return this.http.get<Department[]>(`${this.apiUrl}/${collegeId}/departments`);
    }
    return this.http.get<Department[]>(`${this.apiUrl}/departments`);
  }

  addMissingDepartment(name: string): Observable<Department> {
  return this.http.post<Department>(
    `${this.apiUrl}/departments/add-missing`,
    {
      name: name
    }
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