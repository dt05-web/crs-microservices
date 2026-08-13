// path: api-gateway/src/main/java/vn/edu/crs/apigateway/filter/AuthHeaderFilter.java

// purpose: global filter kiem tra su ton tai cua header Authorization ch0 cac route can dang nhap;
// day CHI la buoc chan som de tiet kiem tai cho service phia sau, KHONG thaythe viec tung
// service tu xac thuc chu ky JWT (xem muc C)
package vn.edu.crs.apigateway.filter;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import java.util.List;
@Component
public class AuthHeaderFilter implements GlobalFilter, Ordered {
    // Cac duong dan KHONG can Header Authorization
    private static final List<String> OPEN_PATHS = List.of(
            "/api/auth/login",
            "/api/public/courses"
    );
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain
            chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();
        boolean isOpen = OPEN_PATHS.stream().anyMatch(path::startsWith);
// GET /api/courses/** la public (xem mon hoc khong can dang nhap),chi POST/PUT/DELETE moi can token
        boolean isPublicCourseRead = path.startsWith("/api/courses") &&
                request.getMethod().name().equals("GET");
        if (isOpen || isPublicCourseRead) {
            return chain.filter(exchange);
        }
        if (!request.getHeaders().containsHeader("Authorization")) {
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }

        return chain.filter(exchange);
    }
    @Override
    public int getOrder() {
        return -1; // chay som, truoc khi request duoc dinh tuyen di
    }
}