# Seller Dashboard: Orders & Questions — Requirements

## Challenge Type
**Full-Stack Developer** — Gradle & Npm

---

## Context

Clara, Product Manager del equipo de Seller Experience, necesita una herramienta donde los vendedores puedan:

- Ver sus órdenes recientes en un solo lugar
- Saber qué se ordenó, en qué cantidad y a qué precio
- Ver y responder preguntas de compradores directamente (actualmente todo va por email)
- El equipo de Ops necesita ver las preguntas más importantes primero

---

## Objetivo #1 — Orders API & Dashboard

- [ ] API backend que provea datos de órdenes para un vendedor
- [ ] Cada orden puede tener uno o más productos, con cantidad y precio unitario al momento de la compra
- [ ] La orden debe incluir al menos: información del comprador, estado de la orden y fecha
- [ ] Las órdenes tienen un ciclo de vida con etapas (ej. una orden nueva no es lo mismo que una enviada o entregada). Las etapas y transiciones válidas son a criterio del desarrollador
- [ ] Frontend dashboard que liste las órdenes recientes del vendedor con capacidad de filtrar/buscar (ej. por estado, rango de fechas, comprador)
- [ ] La aplicación debe tener un dataset pre-cargado que demuestre el sistema con escenarios realistas (múltiples productos, órdenes en distintas etapas, etc.). Este dataset debe poder cargarse mediante un script, seed file, o mecanismo similar
- [ ] Cualquier campo de datos adicional o elemento de UI necesario para que el sistema sea funcional y profesional queda a criterio del desarrollador

---

## Objetivo #2 — Buyer Questions

- [ ] Los compradores pueden dejar preguntas o comentarios en sus órdenes. Cada pregunta debe estar ligada a una orden e incluir al menos un texto. Un comprador puede referenciar un producto específico dentro de la orden si su pregunta es sobre ese ítem
- [ ] Los vendedores deben poder ver las preguntas en cada orden y responder desde la interfaz frontend
- [ ] Las preguntas tienen un ciclo de vida: pueden estar abiertas o resueltas (u otros estados que el desarrollador considere apropiados). El equipo de Ops solo se preocupa por las preguntas sin resolver
- [ ] El equipo de Ops necesita las preguntas sin resolver ordenadas por importancia. **Dado que el equipo de negocio no tiene una fórmula definida, el desarrollador debe decidir e implementar la lógica que determina por qué una pregunta es más importante que otra** (ej. valor de la orden, tiempo de espera, categoría del producto, palabras clave, etc.). Se quiere ver cómo se maneja esta ambigüedad

---

## Objetivo #3 — Flexible Notification System

- [ ] Cada vez que una pregunta sea clasificada como **"High Priority"** o **"Critical"** por la lógica implementada, el sistema debe disparar una notificación
- [ ] Requisito actual: enviar un **email** al vendedor (se puede simular con un log en la consola)
- [ ] El equipo de Marketing ha informado que la próxima semana querrán enviar estas alertas vía **Slack**
- [ ] La semana siguiente vía **SMS**
- [ ] _(Implicación: el sistema de notificaciones debe ser flexible/extensible para soportar nuevos canales sin modificar el código existente)_

---

## Herramientas Permitidas

- Se pueden usar herramientas de GenAI, IDEs agénticos y herramientas de asistencia de código
- **Esto es parte de la evaluación** — se evalúa cómo se colabora con IA, no solo si se usa

---

## Documentación

- [ ] Incluir un **README** que cubra cómo configurar y correr la aplicación (backend y frontend)

---

## Notas Técnicas

- Se puede usar cualquier stack tecnológico (lenguaje, framework, base de datos)
- No se requiere base de datos externa; se puede usar persistencia en memoria o archivos locales
- **La persistencia debe soportar las relaciones entre las distintas entidades del sistema**
- Dar el mejor esfuerzo

---

## Setup del Entorno (HackerRank)

| Componente | Detalle |
|---|---|
| Backend | Spring Boot en puerto **8080** |
| Frontend | Aplicación frontend en puerto **3000** |
| Install | `npm install` (desde `frontend/`) |
| Start | `npm start` (inicia backend y frontend) |
| Test | `npm test` |

### Requisitos del Dev Server (Frontend)
- Puerto **3000**
- Host **0.0.0.0** (escuchar en todas las interfaces)
- Deshabilitar validación de host header (acceso vía proxy)

### Conexión al Backend
```javascript
const backendHost = window.location.host.replace("3000", "8080")
const baseURL = `${window.location.protocol}//${backendHost}`
```
