package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val label: String) {
    ADMIN("Supervisor Admin"),
    SUPERVISOR("Supervisor"),
    TECNICO("Técnico"),
    CONSULTA("Consulta");

    val isSupervisorOrAdmin: Boolean get() = this == SUPERVISOR || this == ADMIN

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: TECNICO
    }
}

enum class NetworkArea(val label: String, val shortLabel: String) {
    AREA_1("Área 1 · Norte", "Área 1"),
    AREA_2("Área 2 · Centro", "Área 2"),
    AREA_3("Área 3 · Este", "Área 3"),
    AREA_4("Área 4 · Oeste", "Área 4");

    companion object {
        fun fromRaw(raw: String?): NetworkArea =
            entries.firstOrNull { it.name == raw } ?: AREA_1
    }
}

enum class CentralStatus(val label: String) {
    ACTIVA("Activa"),
    EN_OBRA("En obra"),
    MANTENIMIENTO("Mantenimiento");

    companion object {
        fun fromRaw(raw: String?): CentralStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVA
    }
}

enum class PortStatus(val label: String) {
    LIBRE("Libre"),
    OCUPADO("Ocupado"),
    RESERVADO("Reservado"),
    DANADO("Dañado");

    companion object {
        fun fromRaw(raw: String?): PortStatus =
            entries.firstOrNull { it.name == raw } ?: LIBRE
    }
}

enum class OnuStatus(val label: String) {
    ACTIVA("Activa"),
    PENDIENTE("Pendiente"),
    SIN_SENAL("Sin señal"),
    RETIRADA("Retirada");

    companion object {
        fun fromRaw(raw: String?): OnuStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVA
    }
}

enum class NodeStatus(val label: String) {
    OPERATIVO("Operativo"),
    DESPLIEGUE("En despliegue"),
    INCIDENCIA("Incidencia");

    companion object {
        fun fromRaw(raw: String?): NodeStatus =
            entries.firstOrNull { it.name == raw } ?: OPERATIVO
    }
}

enum class FatStatus(val label: String) {
    ACTIVA("Activa"),
    PARCIAL("Parcial"),
    SATURADA("Saturada"),
    PENDIENTE("Pendiente");

    companion object {
        fun fromRaw(raw: String?): FatStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVA
    }
}

enum class InstallStatus(val label: String) {
    INSTALADO("Instalado"),
    EN_PROCESO("En proceso"),
    PENDIENTE("Pendiente"),
    SUSPENDIDO("Suspendido");

    companion object {
        fun fromRaw(raw: String?): InstallStatus =
            entries.firstOrNull { it.name == raw } ?: PENDIENTE
    }
}

enum class SupportType(val label: String) {
    INSTALACION("Instalación"),
    REPARACION("Reparación");

    companion object {
        fun fromRaw(raw: String?): SupportType =
            entries.firstOrNull { it.name == raw } ?: INSTALACION
    }
}

enum class InstallationKind(val label: String) {
    INSTALACION_NUEVA("Instalación Nueva"),
    MUDANZA("Mudanza");

    companion object {
        fun fromRaw(raw: String?): InstallationKind =
            entries.firstOrNull { it.name == raw } ?: INSTALACION_NUEVA
    }
}

enum class TicketPriority(val label: String) {
    ALTA("Alta"),
    MEDIA("Media"),
    BAJA("Baja");

    companion object {
        fun fromRaw(raw: String?): TicketPriority =
            entries.firstOrNull { it.name == raw } ?: MEDIA
    }
}

enum class TicketStatus(val label: String) {
    PENDIENTE("Pendiente"),
    EN_PROCESO("En proceso"),
    COMPLETADA("Completada"),
    CANCELADA("Cancelada");

    companion object {
        fun fromRaw(raw: String?): TicketStatus =
            entries.firstOrNull { it.name == raw } ?: PENDIENTE
    }
}

enum class LogCategory(val label: String) {
    INSTALACION("Instalación"),
    REPARACION("Reparación"),
    NODO("Nodo"),
    ODN("ODN"),
    ONU("ONU"),
    FAT("FAT"),
    ALERTA("Alerta"),
    REPORTE("Reporte"),
    SISTEMA("Sistema");

    companion object {
        fun fromRaw(raw: String?): LogCategory =
            entries.firstOrNull { it.name == raw } ?: SISTEMA
    }
}

enum class ReportPeriod(val label: String, val subtitle: String) {
    HOY("Día actual", "Actividades registradas hoy"),
    DIA_ESPECIFICO("Día específico", "Selecciona una fecha existente"),
    SEMANAL("Cierre semanal", "Últimos 7 días"),
    MENSUAL("Cierre mensual", "Últimos 30 días")
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val photoUrl: String = "",
    val avatarKey: String = "default",
    val role: String = UserRole.TECNICO.name,
    val assignedArea: String = NetworkArea.AREA_1.name,
    val biometricEnabled: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val roleEnum: UserRole get() = UserRole.fromRaw(role)
}

@Keep
@IgnoreExtraProperties
data class FiberCentral(
    @DocumentId val id: String = "",
    val userId: String = "",
    val code: String = "",
    val name: String = "",
    val area: String = NetworkArea.AREA_1.name,
    val address: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val capacityPorts: Long = 0L,
    val status: String = CentralStatus.ACTIVA.name,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val areaEnum: NetworkArea get() = NetworkArea.fromRaw(area)
    val statusEnum: CentralStatus get() = CentralStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class FiberOdn(
    @DocumentId val id: String = "",
    val userId: String = "",
    val centralId: String = "",
    val centralCode: String = "",
    val code: String = "",
    val name: String = "",
    val area: String = NetworkArea.AREA_1.name,
    val splitterRatio: String = "1:16",
    val capacityFats: Long = 16L,
    val status: String = CentralStatus.ACTIVA.name,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val areaEnum: NetworkArea get() = NetworkArea.fromRaw(area)
    val statusEnum: CentralStatus get() = CentralStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class FiberOnu(
    @DocumentId val id: String = "",
    val userId: String = "",
    val serialNumber: String = "",
    val model: String = "",
    val fatId: String = "",
    val fatCode: String = "",
    val centralId: String = "",
    val clientName: String = "",
    val area: String = NetworkArea.AREA_1.name,
    val opticalPowerDbm: Double = -18.5,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val status: String = OnuStatus.ACTIVA.name,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val areaEnum: NetworkArea get() = NetworkArea.fromRaw(area)
    val statusEnum: OnuStatus get() = OnuStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class FiberNode(
    @DocumentId val id: String = "",
    val userId: String = "",
    val centralId: String = "",
    val centralCode: String = "",
    val code: String = "",
    val name: String = "",
    val area: String = NetworkArea.AREA_1.name,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val oltModel: String = "",
    val totalFats: Long = 0L,
    val status: String = NodeStatus.OPERATIVO.name,
    val technicianName: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val areaEnum: NetworkArea get() = NetworkArea.fromRaw(area)
    val statusEnum: NodeStatus get() = NodeStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class FatTerminal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nodeId: String = "",
    val nodeCode: String = "",
    val centralId: String = "",
    val odnId: String = "",
    val odnCode: String = "",
    val code: String = "",
    val name: String = "",
    val area: String = NetworkArea.AREA_1.name,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val totalPorts: Long = 8L,
    val usedPorts: Long = 0L,
    val opticalPowerDbm: Double = -18.0,
    val status: String = FatStatus.ACTIVA.name,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val areaEnum: NetworkArea get() = NetworkArea.fromRaw(area)
    val statusEnum: FatStatus get() = FatStatus.fromRaw(status)
    val freePorts: Long get() = (totalPorts - usedPorts).coerceAtLeast(0L)
    val occupancyRatio: Float
        get() = if (totalPorts > 0) (usedPorts.toFloat() / totalPorts.toFloat()).coerceIn(0f, 1f) else 0f
}

@Keep
@IgnoreExtraProperties
data class FatPort(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fatId: String = "",
    val portNumber: Long = 1L,
    val status: String = PortStatus.LIBRE.name,
    val clientName: String = "",
    val onuSerial: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: PortStatus get() = PortStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class FiberClient(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fatId: String = "",
    val fatCode: String = "",
    val nodeId: String = "",
    val area: String = NetworkArea.AREA_1.name,
    val fullName: String = "",
    val contractNumber: String = "",
    val phone: String = "",
    val address: String = "",
    val portNumber: Long = 1L,
    val planMbps: Long = 300L,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val installStatus: String = InstallStatus.PENDIENTE.name,
    val technicianName: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val areaEnum: NetworkArea get() = NetworkArea.fromRaw(area)
    val statusEnum: InstallStatus get() = InstallStatus.fromRaw(installStatus)
}

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ticketCode: String = "",
    val type: String = SupportType.INSTALACION.name,
    val title: String = "",
    val clientName: String = "",
    val contractNumber: String = "",
    val centralId: String = "",
    val centralCode: String = "",
    val odnId: String = "",
    val odnCode: String = "",
    val fatId: String = "",
    val fatCode: String = "",
    val portNumber: Long = 0L,
    val installationType: String = InstallationKind.INSTALACION_NUEVA.name,
    val clientIdNumber: String = "",
    val clientPhone: String = "",
    val visitDate: String = "",
    val fatPowerDbm: Double = 0.0,
    val rosetaPowerDbm: Double = 0.0,
    val dropMeters: Double = 0.0,
    val crew: String = "",
    val sheetPhotoUri: String = "",
    val onuSerial: String = "",
    val area: String = NetworkArea.AREA_1.name,
    val priority: String = TicketPriority.MEDIA.name,
    val status: String = TicketStatus.PENDIENTE.name,
    val technicianName: String = "",
    val address: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val areaEnum: NetworkArea get() = NetworkArea.fromRaw(area)
    val typeEnum: SupportType get() = SupportType.fromRaw(type)
    val installationKindEnum: InstallationKind get() = InstallationKind.fromRaw(installationType)
    val priorityEnum: TicketPriority get() = TicketPriority.fromRaw(priority)
    val statusEnum: TicketStatus get() = TicketStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class Reparacion(
    @DocumentId val id: String = "",
    val userId: String = "",
    val reportId: String = "",
    val sourceInstallationId: String = "",
    val clientName: String = "",
    val clientIdNumber: String = "",
    val clientPhone: String = "",
    val centralId: String = "",
    val centralCode: String = "",
    val odnId: String = "",
    val odnCode: String = "",
    val fatId: String = "",
    val fatCode: String = "",
    val portNumber: Long = 0L,
    val installationType: String = InstallationKind.INSTALACION_NUEVA.name,
    val visitDate: String = "",
    val fatPowerDbm: Double = 0.0,
    val rosetaPowerDbm: Double = 0.0,
    val dropMeters: Double = 0.0,
    val crew: String = "",
    val sheetPhotoUri: String = "",
    val area: String = NetworkArea.AREA_1.name,
    val status: String = TicketStatus.PENDIENTE.name,
    val technicianName: String = "",
    val address: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val repairDate: String = "",
    val repairComments: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val areaEnum: NetworkArea get() = NetworkArea.fromRaw(area)
    val installationKindEnum: InstallationKind get() = InstallationKind.fromRaw(installationType)
    val statusEnum: TicketStatus get() = TicketStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class ActivityLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = LogCategory.SISTEMA.name,
    val area: String = "TODAS",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: LogCategory get() = LogCategory.fromRaw(category)
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
