package adapters.security

import adapters.web.HikeController
import application.usecases.implementation.CurrentSessionImpl
import jakarta.servlet.DispatcherType
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.oauth2.server.resource.introspection.BadOpaqueTokenException
import org.springframework.security.oauth2.server.resource.introspection.OpaqueTokenIntrospector
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter
import org.springframework.security.web.SecurityFilterChain
import org.springframework.web.filter.OncePerRequestFilter

@Configuration(proxyBeanMethods = false)
class SecurityConfiguration {
    @Bean
    fun securityFilterChain(http: HttpSecurity, introspector: OpaqueTokenIntrospector): SecurityFilterChain =
        http
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            // Authentication uses only the Authorization header, with no authentication cookie.
            .csrf { it.disable() }
            .logout { it.disable() }
            .authorizeHttpRequests {
                it.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/hikes", "/api/trails/*/route").permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/session", "/api/hikers").permitAll()
                    .requestMatchers(HttpMethod.DELETE, "/api/session").hasAnyRole("HIKER", "ADMINISTRATOR")
                    .requestMatchers(HttpMethod.GET, "/api/session").hasAnyRole("HIKER", "ADMINISTRATOR")
                    .requestMatchers(HttpMethod.POST, "/api/hikes").hasRole("ORGANIZER")
                    .requestMatchers(HttpMethod.POST, "/api/hikes/*/cancellation").hasAnyRole("ORGANIZER", "ADMINISTRATOR")
                    .requestMatchers(HttpMethod.POST, "/api/hikes/*/sign-ups").hasRole("HIKER")
                    .requestMatchers(HttpMethod.DELETE, "/api/sign-ups/*").hasRole("HIKER")
                    .requestMatchers(HttpMethod.GET, "/api/trails").hasAnyRole("ORGANIZER", "ADMINISTRATOR")
                    .requestMatchers(HttpMethod.GET, "/api/hikers", "/api/reports/trail-usage").hasRole("ADMINISTRATOR")
                    .requestMatchers(HttpMethod.GET, "/api/hikers/*").hasAnyRole("HIKER", "ADMINISTRATOR")
                    .requestMatchers(HttpMethod.POST, "/api/admin/hike-jobs/close",
                        "/api/admin/hike-jobs/remind").hasRole("ADMINISTRATOR")
                    .requestMatchers(HttpMethod.PUT, "/api/hikers/*/profile").hasAnyRole("HIKER", "ADMINISTRATOR")
                    .requestMatchers(HttpMethod.PUT, "/api/hikers/*/membership",
                        "/api/hikers/*/certification").hasRole("ADMINISTRATOR")
                    .anyRequest().denyAll()
            }
            .oauth2ResourceServer { resourceServer ->
                resourceServer.opaqueToken { it.introspector(introspector) }
            }
            .addFilterAfter(ActorContextFilter(), BearerTokenAuthenticationFilter::class.java)
            .build()

    @Bean
    fun sessionIntrospector(sessions: CurrentSessionImpl): OpaqueTokenIntrospector =
        OpaqueTokenIntrospector { token ->
            val session = sessions.resolve(token) ?: throw BadOpaqueTokenException("Invalid session")
            AuthenticatedActorPrincipal(session)
        }
}

private class ActorContextFilter : OncePerRequestFilter() {
    override fun doFilterInternal(
        request: HttpServletRequest, response: HttpServletResponse, chain: FilterChain
    ) {
        val authentication = SecurityContextHolder.getContext().authentication
        val principal = authentication?.principal as? AuthenticatedActorPrincipal
        if (principal != null && authentication.isAuthenticated) {
            request.setAttribute(HikeController.ACTOR, principal.actorContext)
        }
        chain.doFilter(request, response)
    }
}
