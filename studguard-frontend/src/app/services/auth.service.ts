import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { BehaviorSubject, Observable } from 'rxjs';
import { map } from 'rxjs/operators';

export interface User {
  id: number;

  /*
   * Internal authentication value.
   * This contains the College ID entered by the user.
   *
   * Example:
   * 2300671
   */
  username: string;

  email: string;
  fullName: string;
  role: string;

  /*
   * IMPORTANT:
   * Keep this as number because the existing
   * complaint/dashboard code expects the actual
   * college database ID here.
   */
  collegeId: number | null;

  /*
   * Manually entered college name.
   */
  collegeName?: string;

  /*
   * Manually entered department.
   */
  department?: string;

  /*
   * Existing field retained for compatibility.
   */
  departmentId: number | null;

  phone: string;

  designation?: string;

  employeeId?: string;
}

@Injectable({
  providedIn: 'root'
})
export class AuthService {

  private apiUrl =
    'http://localhost:9192/api/auth';

  private currentUserSubject =
    new BehaviorSubject<User | null>(null);

  public currentUser =
    this.currentUserSubject.asObservable();


  constructor(
    private http: HttpClient
  ) {

    const storedUser =
      localStorage.getItem('user');

    if (storedUser) {

      try {

        this.currentUserSubject.next(
          JSON.parse(storedUser)
        );

      } catch (e) {

        localStorage.removeItem('user');

      }
    }
  }


  /*
   * User enters College ID.
   *
   * Internally the backend still receives it as
   * username so the existing Spring Security system
   * continues working.
   */
  login(
    collegeId: string,
    password: string
  ): Observable<any> {

    return this.http.post(
      `${this.apiUrl}/login`,
      {
        username: collegeId,
        password: password
      }
    ).pipe(

      map((response: any) => {

        if (
          response &&
          response.token
        ) {

          localStorage.setItem(
            'token',
            response.token
          );

          localStorage.setItem(
            'user',
            JSON.stringify(response)
          );

          this.currentUserSubject.next(
            response
          );
        }

        return response;

      })
    );
  }


  register(
    userData: any
  ): Observable<any> {

    return this.http.post(
      `${this.apiUrl}/register`,
      userData
    );
  }


  checkUsername(
    username: string
  ): Observable<any> {

    return this.http.get(
      `${this.apiUrl}/check-username?username=${username}`
    );
  }


  checkEmail(
    email: string
  ): Observable<any> {

    return this.http.get(
      `${this.apiUrl}/check-email?email=${email}`
    );
  }


  logout(): void {

    localStorage.removeItem('token');
    localStorage.removeItem('user');

    this.currentUserSubject.next(null);
  }


  getToken(): string | null {

    return localStorage.getItem('token');
  }


  isLoggedIn(): boolean {

    return !!this.getToken();
  }


  getUser(): User | null {

    return this.currentUserSubject.value;
  }


  hasRole(role: string): boolean {

    const user =
      this.getUser();

    return user
      ? user.role === role
      : false;
  }


  isStudent(): boolean {

    return this.hasRole('STUDENT');
  }


  isFaculty(): boolean {

    return this.hasRole('FACULTY');
  }


  isCollegeAdmin(): boolean {

    return this.hasRole('COLLEGE_ADMIN');
  }


  isSuperAdmin(): boolean {

    return this.hasRole('SUPER_ADMIN');
  }
}