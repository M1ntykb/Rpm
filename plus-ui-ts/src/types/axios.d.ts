export {};
declare module 'axios' {
  interface AxiosRequestConfig {
    /** 业务/HTTP 失败时不弹全局 toast（附属模块软失败用） */
    silentError?: boolean;
  }
  interface AxiosResponse<T = any> {
    code: number;
    msg: string;
    rows: T;
    total: number;
    traceId?: string;
  }
}
