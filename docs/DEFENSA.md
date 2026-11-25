# Defensa de MPAZ Ticket

Prepara los tres perfiles con datos ficticios en el mismo emulador. Si ya hay una versión debug instalada con otra firma, usa un emulador limpio para instalar el APK release.

| Tiempo | Qué mostrar |
| --- | --- |
| 0–2 min | Explica cómo se informaba un problema en la Escuela Escritora Marcela Paz y abre la app. Levanta Spring Boot y consulta `/api/health`. |
| 2–5 min | Como solicitante, crea un reporte de mobiliario. Intenta enviarlo vacío, completa los campos y guarda el código. Puedes adjuntar una foto ficticia. |
| 5–8 min | Como TI, abre el código, sube la prioridad y asígnalo a **Auxiliar Demo**. Inicia sesión con ese nombre en el perfil Mantenimiento, marca **En proceso** y luego **Solucionado**. Vuelve a TI y cierra el ticket. |
| 8–10 min | Abre el historial. Sigue el trayecto desde Compose a `TicketViewModel`, `TicketRepository`, Retrofit, el controlador y H2. Explica cómo Room conserva cambios pendientes. |
| 10–12 min | Actualiza la tarjeta de JSONPlaceholder en Inicio. Ejecuta una prueba de permisos o de sincronización y explica qué falla si se rompe la regla. |
| 12–15 min | Demuestra un ajuste pequeño y explica dónde se firma el release. Muestra tus aportes reales en GitHub y Trello. |

## Cambio para practicar

Pide que el título de un ticket tenga al menos seis caracteres. Localiza el mínimo de cuatro en `TicketRules.validar` y en `@Size` de `TicketPayload`. Cambia ambos valores y actualiza la prueba de validación. Reinicia el microservicio y demuestra que un título de cinco caracteres se rechaza y uno de seis se guarda. Practica el cambio antes de la defensa en una copia de trabajo.

## Prueba individual

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests '*TicketRulesTest'
.\gradlew.bat -p backend test --tests '*TicketApiIntegrationTest'
```

Durante la demostración usa cuentas como `solicitante@example.test`, `ti@example.test` y `auxiliar@example.test`. El nombre escrito al asignar un ticket debe coincidir con el de la cuenta de mantenimiento.
