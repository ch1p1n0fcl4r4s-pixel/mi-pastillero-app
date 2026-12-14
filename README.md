# Mi Pastillero

App Android para recordar la toma de medicamentos. Está pensada sobre todo para adultos mayores con enfermedades crónicas (hipertensión, diabetes, etc.) y para los familiares que los cuidan.

Proyecto de la materia **Desarrollo de Aplicaciones Móviles** — Ingeniería en Sistemas Computacionales, TecNM campus Lázaro Cárdenas. Periodo AGO-DIC 2026.

## ¿Qué hace?

- Registrar medicamentos con nombre, dosis, indicaciones y uno o varios horarios al día.
- Atajo para tratamientos "cada 8 horas", "cada 12 horas", etc.
- Notificación a la hora de cada toma, con botones **Ya la tomé** y **Posponer 10 min**.
- Pantalla **Hoy** con las tomas del día y su estado (pendiente, atrasada, tomada u omitida).
- Control opcional de pastillas: se descuentan solas y la app avisa cuando quedan 5 o menos.
- **Historial** de los últimos 7 días con el porcentaje de cumplimiento.
- Compartir ese reporte por WhatsApp, correo, etc. con el médico o un familiar.
- Pausar los recordatorios de un medicamento sin borrarlo.
- Los recordatorios se vuelven a programar solos si el teléfono se reinicia.

La app funciona completamente sin internet. Todo se guarda en el teléfono (SQLite), así que no hay cuentas, servidores ni datos de salud fuera del dispositivo.

## Descargar el APK

Cada vez que se sube código a `main`, GitHub Actions compila la app:

1. Entra a la pestaña **Actions** del repositorio.
2. Abre la ejecución más reciente de **Compilar APK** (debe tener palomita verde).
3. Hasta abajo, en **Artifacts**, descarga `MiPastillero-apk`. Es un zip que trae el `MiPastillero.apk`.

Para tener una versión fija en **Releases**, crea una etiqueta:

```bash
git tag v1.0
git push origin v1.0
```

### Instalar en el celular

1. Pasa el `.apk` al teléfono y ábrelo.
2. Android va a pedir permiso para "instalar apps de origen desconocido"; acéptalo solo para esa instalación.
3. Al abrir la app por primera vez, permite las notificaciones (Android 13 o superior).

Requisito: Android 8.0 o superior.

## Tecnologías

| | |
|---|---|
| Lenguaje | Kotlin |
| UI | Vistas XML + Material Design 3 |
| Arquitectura | MVVM (ViewModel + LiveData + Repositorio) |
| Base de datos | SQLite (`SQLiteOpenHelper`) |
| Recordatorios | `AlarmManager` + notificaciones |
| Asincronía | Corrutinas de Kotlin |
| Compilación | Gradle 8.7, AGP 8.5, GitHub Actions |

## Arquitectura

Se usa **MVVM**. Las pantallas (Activities y Fragments) solo muestran datos y avisan al ViewModel de lo que hace el usuario. El ViewModel guarda el estado de la pantalla y llama al repositorio. El repositorio es lo único que habla con SQLite.

```mermaid
flowchart TD
    subgraph Vista
        MA[MainActivity]
        HF[HoyFragment]
        MF[MedicamentosFragment]
        HiF[HistorialFragment]
        EA[EditarMedicamentoActivity]
    end
    subgraph ViewModel
        HVM[HoyViewModel]
        MVM[MedicamentosViewModel]
        HiVM[HistorialViewModel]
        EVM[EditarMedicamentoViewModel]
    end
    subgraph Datos
        R[PastilleroRepository]
        DB[(SQLite)]
        P[PlanDeTomas]
    end
    subgraph Recordatorios
        AL[Recordatorios / AlarmManager]
        RR[RecordatorioReceiver]
        AR[ArranqueReceiver]
        N[Notificaciones]
    end

    MA --> HF & MF & HiF
    HF --> HVM
    MF --> MVM
    HiF --> HiVM
    EA --> EVM
    HVM & MVM & HiVM & EVM --> R
    R --> DB
    R --> P
    EVM --> AL
    AL --> RR
    RR --> N
    RR --> R
    AR --> AL
```

### Modelo de datos

```mermaid
erDiagram
    MEDICAMENTOS ||--o{ TOMAS : registra
    MEDICAMENTOS {
        int id PK
        text nombre
        text dosis
        text notas
        text horarios "08:00,14:00,20:00"
        int existencias "nulo = sin control"
        int activo
        text creado
    }
    TOMAS {
        int id PK
        int medicamento_id FK
        text fecha
        text hora
        text estado "TOMADA u OMITIDA"
    }
```

Solo se guardan las tomas que el usuario marcó. Las pendientes y atrasadas se calculan cruzando los horarios con la hora actual, en `PlanDeTomas`.

### Estructura de carpetas

```
app/src/main/java/mx/tecnm/mipastillero/
├── data/            modelos, SQLite y repositorio
├── recordatorios/   alarmas, notificaciones y receivers
├── ui/
│   ├── hoy/
│   ├── medicamentos/
│   ├── historial/
│   └── editar/
└── util/            cálculos de tomas y funciones de apoyo
```

## Compilar en tu computadora

Con Android Studio (Ladybug o más nuevo):

1. `File > Open` y elegir la carpeta del proyecto.
2. Esperar a que Gradle sincronice.
3. Conectar un teléfono con depuración USB o crear un emulador y darle **Run**.

Desde terminal:

```bash
./gradlew assembleDebug          # genera app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest      # corre las pruebas unitarias
```

## Pruebas

Las pruebas unitarias están en `app/src/test` y revisan la lógica de cálculo de tomas: generación de horarios "cada N horas", estados de las tomas, tomas que no deben contar si el medicamento se registró después y el porcentaje de cumplimiento. Se ejecutan también en GitHub Actions antes de compilar el APK.

## Equipo

| Nombre | Número de control |
|---|---|
| | |
| | |
