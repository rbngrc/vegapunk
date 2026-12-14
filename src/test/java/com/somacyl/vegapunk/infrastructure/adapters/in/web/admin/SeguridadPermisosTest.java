package com.somacyl.vegapunk.infrastructure.adapters.in.web.admin;

import com.somacyl.vegapunk.application.auth.AuthService;
import com.somacyl.vegapunk.application.auth.AutorizacionDenegadaException;
import com.somacyl.vegapunk.application.auth.PasswordHasher;
import com.somacyl.vegapunk.application.auth.Sesion;
import com.somacyl.vegapunk.application.seguridad.AccesosUsuarioService;
import com.somacyl.vegapunk.application.seguridad.CatalogoPermisosService;
import com.somacyl.vegapunk.application.seguridad.PermisosEfectivosService;
import com.somacyl.vegapunk.application.seguridad.RolesDefinicionService;
import com.somacyl.vegapunk.domain.model.usuario.App;
import com.somacyl.vegapunk.domain.model.usuario.Rol;
import com.somacyl.vegapunk.domain.model.usuario.Usuario;
import com.somacyl.vegapunk.domain.port.out.UsuarioRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad.PermisoDbo;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad.PermisoJpaRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad.RolDefinicionDbo;
import com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa.seguridad.RolDefinicionJpaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Permisos granulares, roles personalizados y aislamiento entre aplicaciones.
 * Todo el estado es de la BBDD H2 en memoria de esta clase.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:vegapunk-seguridad;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
@AutoConfigureMockMvc
class SeguridadPermisosTest {

    private static final String CLAVE = "clave-secreta-1";

    @Autowired private UsuarioRepository usuarios;
    @Autowired private PermisoJpaRepository permisosRepo;
    @Autowired private RolDefinicionJpaRepository rolesRepo;
    @Autowired private CatalogoPermisosService catalogo;
    @Autowired private RolesDefinicionService rolesDef;
    @Autowired private AccesosUsuarioService accesos;
    @Autowired private PermisosEfectivosService efectivos;
    @Autowired private AuthService authService;
    @Autowired private MockMvc mockMvc;

    private Usuario crearUsuario(String username, App app, Rol rol) {
        Usuario u = Usuario.crearNuevo(username, username + "@" + app.name().toLowerCase() + ".local",
                PasswordHasher.hash(CLAVE), "Nom", "Ape", rol, app);
        return usuarios.guardar(u);
    }

    private Sesion sesionDe(Usuario u) {
        return new Sesion(u.getId(), u.getUsername(), u.getRol(), u.getApp(), null);
    }

    private Sesion plataforma() {
        Usuario u = usuarios.buscarPorUsernameYApp("platseg", App.EGGHEAD)
                .orElseGet(() -> crearUsuario("platseg", App.EGGHEAD, Rol.EGGHEAD_ADMIN));
        return sesionDe(u);
    }

    private CatalogoPermisosService.PermisoDto permiso(App app, String codigo) {
        int punto = codigo.indexOf('.');
        return catalogo.crear(plataforma(), app,
                new CatalogoPermisosService.PermisoAlta(codigo, codigo.substring(0, punto),
                        codigo.substring(punto + 1), codigo, null, List.of("GLOBAL")));
    }

    @Test
    void sincronizarCatalogoEsIdempotenteYRespetaLaAppDeLaSesion() {
        var sync = List.of(new CatalogoPermisosService.PermisoSync(
                "parcelas.consultar", "Parcelas consultar", null, List.of("GLOBAL")));

        assertThat(catalogo.sincronizar(plataforma(), App.FRANKY, sync)).isEqualTo(1);
        assertThat(catalogo.sincronizar(plataforma(), App.FRANKY, sync)).isEqualTo(1);
        assertThat(permisosRepo.findByAppAndCodigo(App.FRANKY, "parcelas.consultar")).isPresent();
        assertThat(permisosRepo.findByAppOrderByCodigoAsc(App.FRANKY).stream()
                .filter(p -> p.getCodigo().equals("parcelas.consultar")).count()).isEqualTo(1);

        Usuario operador = crearUsuario("op-sync", App.FRANKY, Rol.CAMIONERO);
        assertThatThrownBy(() -> catalogo.sincronizar(sesionDe(operador), App.FRANKY, sync))
                .isInstanceOf(AutorizacionDenegadaException.class);

        Usuario adminFranky = crearUsuario("adm-sync", App.FRANKY, Rol.ADMIN_GENERAL);
        var syncRobin = List.of(new CatalogoPermisosService.PermisoSync(
                "presupuestos.consultar", "Presupuestos consultar", null, List.of("GLOBAL")));
        assertThatThrownBy(() -> catalogo.sincronizar(sesionDe(adminFranky), App.ROBIN, syncRobin))
                .isInstanceOf(AutorizacionDenegadaException.class);
        // Y si puede sincronizar su propia aplicacion.
        assertThat(catalogo.sincronizar(sesionDe(adminFranky), App.FRANKY, sync)).isEqualTo(1);
    }

    @Test
    void rolPersonalizadoAportaPermisosSoloEnSuAplicacion() {
        var permisoParcelas = permiso(App.FRANKY, "parcelas.crear");
        var permisoRobin = permiso(App.ROBIN, "presupuestos.crear");

        Usuario adminFranky = crearUsuario("adm-rol1", App.FRANKY, Rol.ADMIN_GENERAL);
        var rol = rolesDef.crear(sesionDe(adminFranky), App.FRANKY, "OPERARIO_ZONA_1", "Operario zona", null);
        rolesDef.fijarPermisos(sesionDe(adminFranky), rol.id(),
                List.of(new RolesDefinicionService.RolPermisoDto(permisoParcelas.id(),
                        permisoParcelas.codigo(), "GLOBAL")));

        // Un permiso de otra aplicacion no puede entrar en el rol.
        assertThatThrownBy(() -> rolesDef.fijarPermisos(sesionDe(adminFranky), rol.id(),
                List.of(new RolesDefinicionService.RolPermisoDto(permisoRobin.id(),
                        permisoRobin.codigo(), "GLOBAL"))))
                .isInstanceOf(IllegalArgumentException.class);

        Usuario operador = crearUsuario("op-rol1", App.FRANKY, Rol.CAMIONERO);
        accesos.asignarRol(sesionDe(adminFranky), operador.getId(), rol.id());

        var efectivosFranky = efectivos.efectivosDe(operador, App.FRANKY);
        assertThat(efectivosFranky).extracting(PermisosEfectivosService.PermisoEfectivoDto::codigo)
                .contains("parcelas.crear");
        assertThat(efectivosFranky.get(0).origen()).isEqualTo("ROL:OPERARIO_ZONA_1");

        // Aislamiento: en ROBIN no tiene nada y el rol no se le puede asignar
        // a un usuario de otra aplicacion (la plataforma lo intenta y salta la
        // incompatibilidad; un admin de Franky ni siquiera llega a intentarlo).
        assertThat(efectivos.efectivosDe(operador, App.ROBIN)).isEmpty();
        Usuario deRobin = crearUsuario("robin-rol1", App.ROBIN, Rol.ROBIN_EMPRESA);
        assertThatThrownBy(() -> accesos.asignarRol(plataforma(), deRobin.getId(), rol.id()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> accesos.asignarRol(sesionDe(adminFranky), deRobin.getId(), rol.id()))
                .isInstanceOf(AutorizacionDenegadaException.class);
    }

    @Test
    void denegacionExplicitaGanaSobreElRol() {
        var permiso = permiso(App.FRANKY, "lotes.consultar");
        Usuario adminFranky = crearUsuario("adm-den", App.FRANKY, Rol.ADMIN_GENERAL);
        var rol = rolesDef.crear(sesionDe(adminFranky), App.FRANKY, "LOTES_LECTOR", "Lotes lector", null);
        rolesDef.fijarPermisos(sesionDe(adminFranky), rol.id(),
                List.of(new RolesDefinicionService.RolPermisoDto(permiso.id(), permiso.codigo(), "GLOBAL")));
        Usuario operador = crearUsuario("op-den", App.FRANKY, Rol.AGENTE_FORESTAL_OPERARIO);
        accesos.asignarRol(sesionDe(adminFranky), operador.getId(), rol.id());
        assertThat(efectivos.tienePermiso(operador, App.FRANKY, "lotes.consultar")).isTrue();

        accesos.denegarPermiso(sesionDe(adminFranky), operador.getId(), permiso.id());
        assertThat(efectivos.tienePermiso(operador, App.FRANKY, "lotes.consultar")).isFalse();

        accesos.quitarDenegacion(sesionDe(adminFranky), operador.getId(), permiso.id());
        assertThat(efectivos.tienePermiso(operador, App.FRANKY, "lotes.consultar")).isTrue();
    }

    @Test
    void rolesDeSistemaEstanProtegidosYSePuedenDuplicar() {
        RolDefinicionDbo sistema = new RolDefinicionDbo();
        sistema.setApp(App.FRANKY);
        sistema.setCodigo("ADMIN_GENERAL");
        sistema.setNombre("Administrador general");
        sistema.setActivo(true);
        sistema.setSistema(true);
        LocalDateTime ahora = LocalDateTime.now();
        sistema.setCreadoEn(ahora);
        sistema.setActualizadoEn(ahora);
        var guardado = rolesRepo.save(sistema);

        Sesion plataforma = plataforma();
        assertThatThrownBy(() -> rolesDef.actualizar(plataforma, guardado.getId(), "Otro", null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> rolesDef.cambiarActivo(plataforma, guardado.getId(), false))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> rolesDef.eliminar(plataforma, guardado.getId()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> rolesDef.fijarPermisos(plataforma, guardado.getId(), List.of()))
                .isInstanceOf(IllegalArgumentException.class);

        var copia = rolesDef.duplicar(plataforma, guardado.getId(), "ADMIN_GENERAL_COPIA", null);
        assertThat(copia.sistema()).isFalse();
        assertThat(copia.activo()).isTrue();
    }

    @Test
    void noSePuedeEliminarUnRolConUsuariosNiAsignarUnoDesactivado() {
        Usuario adminFranky = crearUsuario("adm-del", App.FRANKY, Rol.ADMIN_GENERAL);
        var rol = rolesDef.crear(sesionDe(adminFranky), App.FRANKY, "TEMP_DEL", "Temporal", null);
        Usuario operador = crearUsuario("op-del", App.FRANKY, Rol.CAMIONERO);
        accesos.asignarRol(sesionDe(adminFranky), operador.getId(), rol.id());

        assertThatThrownBy(() -> rolesDef.eliminar(sesionDe(adminFranky), rol.id()))
                .isInstanceOf(IllegalArgumentException.class);

        accesos.retirarRol(sesionDe(adminFranky), operador.getId(), rol.id());
        rolesDef.cambiarActivo(sesionDe(adminFranky), rol.id(), false);
        assertThatThrownBy(() -> accesos.asignarRol(sesionDe(adminFranky), operador.getId(), rol.id()))
                .isInstanceOf(IllegalArgumentException.class);

        rolesDef.eliminar(sesionDe(adminFranky), rol.id());
        assertThat(rolesRepo.existsByAppAndCodigo(App.FRANKY, "TEMP_DEL")).isFalse();
    }

    @Test
    void endpointPermisosRespondeSegunElTokenYElCodigo() throws Exception {
        var permiso = permiso(App.FRANKY, "centros.consultar");
        Usuario adminFranky = crearUsuario("adm-ep", App.FRANKY, Rol.ADMIN_GENERAL);
        var rol = rolesDef.crear(sesionDe(adminFranky), App.FRANKY, "CENTROS_LECTOR", "Centros lector", null);
        rolesDef.fijarPermisos(sesionDe(adminFranky), rol.id(),
                List.of(new RolesDefinicionService.RolPermisoDto(permiso.id(), permiso.codigo(), "GLOBAL")));
        Usuario operador = crearUsuario("op-ep", App.FRANKY, Rol.CAMIONERO);
        accesos.asignarRol(sesionDe(adminFranky), operador.getId(), rol.id());

        var login = new com.somacyl.vegapunk.application.usuario.dto.LoginRequest();
        login.setUsername("op-ep");
        login.setPassword(CLAVE);
        login.setApp("FRANKY");
        String token = authService.login(login).orElseThrow().getToken();

        mockMvc.perform(get("/api/v1/auth/permisos?codigo=centros.consultar")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.autorizado").value(true))
                .andExpect(jsonPath("$.permisos[0].codigo").value("centros.consultar"))
                .andExpect(jsonPath("$.permisos[0].origen").value("ROL:CENTROS_LECTOR"));

        mockMvc.perform(get("/api/v1/auth/permisos?codigo=parcelas.eliminar")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.autorizado").value(false));

        mockMvc.perform(get("/api/v1/auth/permisos"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.permisos[0].codigo").value("centros.consultar"))
                .andExpect(jsonPath("$.permisos[0].alcance").value("GLOBAL"));
    }

    @Test
    void elAdministradorDeFrankyConservaSuCapacidadCompleta() {
        permiso(App.FRANKY, "parcelas.eliminar");
        permiso(App.FRANKY, "transportes.crear");
        Usuario adminFranky = crearUsuario("adm-full", App.FRANKY, Rol.ADMIN_GENERAL);
        var concedidos = efectivos.efectivosDe(adminFranky, App.FRANKY);
        assertThat(concedidos).extracting(PermisosEfectivosService.PermisoEfectivoDto::codigo)
                .contains("parcelas.eliminar", "transportes.crear");
        assertThat(concedidos.get(0).origen()).startsWith("ROL_SISTEMA:");
    }
}
