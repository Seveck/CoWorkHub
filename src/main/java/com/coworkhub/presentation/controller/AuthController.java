package com.coworkhub.presentation.controller;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.coworkhub.business.dto.LoginRequest;
import com.coworkhub.business.dto.ProfileResponse;
import com.coworkhub.business.dto.TokenResponse;
import com.coworkhub.presentation.doc.ApiErrorResponses;
import com.coworkhub.security.AuthenticatedUser;
import com.coworkhub.security.JwtService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "Autenticación", description = "Inicio de sesión con JWT y datos del usuario autenticado (RF-11, RF-14).")
@RestController
@RequestMapping("/auth")
public class AuthController {

    private static final String LOGIN_EXAMPLE = """
            {
              "usuario": "admin",
              "contrasena": "admin123"
            }
            """;

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthController(AuthenticationManager authenticationManager, JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @Operation(summary = "Iniciar sesión", description = """
            Verifica el usuario y la contraseña y devuelve un JWT que vence en 60 minutos. Copie el token en el \
            botón **Authorize** para probar los demás endpoints.""")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "Token emitido")
    @ApiResponse(responseCode = "400", ref = ApiErrorResponses.VALIDATION)
    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody @io.swagger.v3.oas.annotations.parameters.RequestBody(
            content = @Content(examples = @ExampleObject(name = "admin", value = LOGIN_EXAMPLE))) LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(request.usuario(), request.contrasena()));
        AuthenticatedUser user = (AuthenticatedUser) authentication.getPrincipal();
        return new TokenResponse(jwtService.issue(user), "Bearer", jwtService.expiration().toSeconds());
    }

    @Operation(summary = "Perfil del usuario autenticado", description = "Usuario, rol y miembroId del token. "
            + "El miembroId es null para ADMIN y RECEPTIONIST.")
    @ApiResponse(responseCode = "200", description = "Datos del token")
    @GetMapping("/perfil")
    public ProfileResponse profile(@Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser user) {
        return new ProfileResponse(user.username(), user.role(), user.memberId());
    }
}
