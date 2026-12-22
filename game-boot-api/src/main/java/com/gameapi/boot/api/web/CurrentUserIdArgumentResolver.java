package com.gameapi.boot.api.web;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/** 将 {@link CurrentUserId} 参数解析为已校验的用户 ID。 */
@Component
@RequiredArgsConstructor
public class CurrentUserIdArgumentResolver implements HandlerMethodArgumentResolver {

    /** Bearer Token 解析器。 */
    private final BearerTokenResolver bearerTokenResolver;

    /**
     * 仅处理带 {@link CurrentUserId} 的参数。
     *
     * @param parameter 方法参数
     * @return 需要解析时返回 true
     */
    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(CurrentUserId.class);
    }

    /**
     * 解析当前用户 ID。
     *
     * @param parameter 方法参数
     * @param mavContainer 视图容器
     * @param webRequest 当前请求
     * @param binderFactory 绑定工厂
     * @return 用户 ID
     */
    @Override
    public Object resolveArgument(
            MethodParameter parameter,
            ModelAndViewContainer mavContainer,
            NativeWebRequest webRequest,
            WebDataBinderFactory binderFactory) {
        HttpServletRequest request = webRequest.getNativeRequest(HttpServletRequest.class);
        if (request == null) {
            throw new IllegalStateException("http request is required");
        }
        return bearerTokenResolver.requireUserId(request);
    }
}
