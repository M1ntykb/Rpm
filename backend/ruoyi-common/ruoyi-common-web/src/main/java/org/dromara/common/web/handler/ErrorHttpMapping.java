package org.dromara.common.web.handler;

import org.dromara.common.core.constant.HttpStatus;

/**
 * FIND-16：JSON API 的 HTTP 状态与 body.code 对照。
 *
 * <p>RuoYi 前端 axios 只读 {@code body.code}（见 plus-ui-ts {@code request.ts}），因此<strong>业务 JSON
 * 接口保持 HTTP 200</strong>，语义放在 body.code。HTTP 状态仅用于 SSE 认证失败（401）与连接中断（500）。</p>
 *
 * <p>body.code 约定（不改变既有客户端分支）：</p>
 * <ul>
 *   <li>200 成功</li>
 *   <li>400 参数/JSON/路径变量（仅当 handler 已显式写入该码；校验失败历史为 500，本轮不改）</li>
 *   <li>401 认证失败</li>
 *   <li>404 路由不存在</li>
 *   <li>405 方法不支持</li>
 *   <li>500 未知异常，或 {@code ServiceException} 未带业务码</li>
 *   <li>5xxxxx 业务码：{@code ServiceException.getCode()} 原样放入 body.code</li>
 * </ul>
 */
public final class ErrorHttpMapping {

    private ErrorHttpMapping() {
    }

    public static int serviceExceptionBodyCode(Integer code) {
        return code != null ? code : HttpStatus.ERROR;
    }

    public static int methodNotAllowed() {
        return HttpStatus.BAD_METHOD;
    }

    public static int badRequest() {
        return HttpStatus.BAD_REQUEST;
    }

    public static int notFound() {
        return HttpStatus.NOT_FOUND;
    }

    public static int unauthorized() {
        return HttpStatus.UNAUTHORIZED;
    }

    public static int serverError() {
        return HttpStatus.ERROR;
    }
}
