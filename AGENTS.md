# Instrucciones permanentes para agentes (OpenCode)

## Ciclo de vida de Vegapunk: manual, fuera del alcance del agente

El arranque de Vegapunk lo controla el usuario mediante `.\start-vegapunk.ps1`
(perfil `postgres`, DataSource secundario de monitorización de Egghead activo,
credenciales pedidas por consola segura).

- Nunca arrancar Vegapunk automáticamente después de modificar código.
- Nunca reiniciar ni detener Vegapunk.
- Nunca matar procesos que ocupen el puerto 8080.
- Nunca lanzar `spring-boot:run` para dejar Vegapunk ejecutándose en segundo plano.
- No sustituir una instancia de Vegapunk que ya esté funcionando.
- Se permite compilar, ejecutar tests y realizar comprobaciones que no
  sustituyan el proceso en ejecución.
- Si una validación requiere levantar Vegapunk, indicar que debe hacerlo
  manualmente el usuario mediante `.\start-vegapunk.ps1`.
- No modificar las variables de entorno ni las credenciales de monitorización.
- No modificar Franky ni Robin por esta tarea.
