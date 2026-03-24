import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class ChatService {

  private BASE_URL = 'http://localhost:8080/chat';

  constructor(private http: HttpClient) {}

  askStudent(question: string): Observable<string> {
    return this.http.get(`${this.BASE_URL}/student`, {
      params: new HttpParams().set('question', question),
      responseType: 'text'
    });
  }

  askInvoice(question: string): Observable<string> {
    return this.http.get(`${this.BASE_URL}/invoice`, {
      params: new HttpParams().set('question', question),
      responseType: 'text'
    });
  }

  askImportUser(question: string): Observable<string> {
    return this.http.get(`${this.BASE_URL}/import/user`, {
      params: new HttpParams().set('question', question),
      responseType: 'text'
    });
  }

  askImportAdmin(question: string): Observable<string> {
    return this.http.get(`${this.BASE_URL}/import/admin`, {
      params: new HttpParams().set('question', question),
      responseType: 'text'
    });
  }
}