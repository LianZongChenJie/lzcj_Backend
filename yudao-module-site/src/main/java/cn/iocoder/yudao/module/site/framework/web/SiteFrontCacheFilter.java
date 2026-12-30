package cn.iocoder.yudao.module.site.framework.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.util.DigestUtils;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;

/**
 * 展示端接口（/cms/api/**）缓存过滤器
 *
 * 说明：
 * 1. 后端默认安全头对**所有**响应下发 {@code Cache-Control: no-cache, no-store, max-age=0, must-revalidate}
 *    （见 YudaoWebSecurityConfigurerAdapter 未关闭 cacheControl），展示端每次请求都要回源；
 * 2. 这里对公网只读接口显式覆盖为「60 秒短缓存 + ETag 校验」：
 *    命中 If-None-Match 直接返回 304，节省带宽；60 秒过期保证运营修改内容后展示端快速生效；
 * 3. 缓存头通过 {@code setHeader} 先行设置，Spring Security 的 CacheControlHeadersWriter 检测到
 *    响应已存在 Cache-Control 时会跳过默认写入，因此该覆盖生效；
 * 4. 仅作用于 GET 读接口，不涉及写操作与管理端（/admin-api）接口。
 *
 * @author 联纵宸捷
 */
public class SiteFrontCacheFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        // 只缓存 GET 读接口，其余（写操作）直接放行
        if (!"GET".equalsIgnoreCase(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }
        // 公网读接口允许浏览器/CDN 短缓存 60 秒
        response.setHeader("Cache-Control", "public, max-age=60");
        ContentCachingResponseWrapper wrapper = new ContentCachingResponseWrapper(response);
        try {
            filterChain.doFilter(request, wrapper);
        } catch (ServletException | IOException ex) {
            // 异常响应原样写回，交由全局异常处理
            wrapper.copyBodyToResponse();
            throw ex;
        }
        byte[] body = wrapper.getContentAsByteArray();
        int status = wrapper.getStatus();
        if (status >= 200 && status < 300 && body.length > 0) {
            // 用响应体 MD5 作为 ETag
            String etag = DigestUtils.md5DigestAsHex(body);
            wrapper.setHeader("ETag", "\"" + etag + "\"");
            if (("\"" + etag + "\"").equals(request.getHeader("If-None-Match"))) {
                // 命中协商缓存：返回 304，不回写响应体
                wrapper.setStatus(HttpStatus.NOT_MODIFIED.value());
                wrapper.setContentLength(0);
                return;
            }
        }
        wrapper.copyBodyToResponse();
    }

}
