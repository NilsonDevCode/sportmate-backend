package com.sportmate.backend.operator.presentation.constant;

public final class OperatorMenuConstant {

    public static final String MENU = """
            ================================================
                       SPORTMATE - ADMINISTRACIÓN
            ================================================
             1. Registrar ayuntamiento
             2. Consultar ayuntamientos
             3. Dar de baja ayuntamiento
             4. Crear administrador municipal
             5. Modificar administrador municipal
             6. Deshabilitar administrador municipal
             7. Eliminar administrador municipal
             8. Restablecer contraseña municipal
             9. Restablecer MFA municipal
            10. Consultar usuarios
            11. Deshabilitar usuario
            12. Revocar sesiones
            13. Consultar estadísticas
            14. Consultar auditoría
             0. Salir
            ================================================
            """;
    public static final int EXIT = 0;
    public static final int REGISTER_HALL = 1;
    public static final int LIST_HALLS = 2;
    public static final int RETIRE_HALL = 3;
    public static final int CREATE_STAFF = 4;
    public static final int UPDATE_STAFF = 5;
    public static final int DISABLE_STAFF = 6;
    public static final int DELETE_STAFF = 7;
    public static final int RESET_PASSWORD = 8;
    public static final int RESET_MFA = 9;
    public static final int LIST_USERS = 10;
    public static final int DISABLE_USER = 11;
    public static final int REVOKE_SESSIONS = 12;
    public static final int STATISTICS = 13;
    public static final int AUDIT = 14;
    public static final int MUNICIPALITY_SCOPE = 1;
    public static final int LOCALITY_SCOPE = 2;
    public static final String OPTION = "Opción: ";
    public static final String HALL_ID = "UUID del ayuntamiento: ";
    public static final String USER_ID = "UUID del usuario: ";
    public static final String MUNICIPALITY_QUERY = "Buscar municipio por nombre: ";
    public static final String MUNICIPALITY_ID = "ID del municipio: ";
    public static final String LOCALITY_ID = "ID de la localidad: ";
    public static final String EMAIL = "Correo: ";
    public static final String EMAIL_SEARCH = "Buscar por correo (vacío = todos): ";
    public static final String FIRST_NAME = "Nombre: ";
    public static final String LAST_NAME = "Apellidos: ";
    public static final String SCOPE = "Ámbito (1 = municipio completo, 2 = localidad): ";
    public static final String PAGE = "Página (0 = primera, 50 registros por página): ";
    public static final String CONFIRM = "Escribe CONFIRMAR para ejecutar: ";
    public static final String CONFIRM_IDENTITY = "Identidad verificada y operación autorizada. Escribe CONFIRMAR: ";
    public static final String CONFIRM_VALUE = "CONFIRMAR";
    public static final String TEMPORARY_PASSWORD = "Contraseña temporal (entrega privada, no guardar): ";
    public static final String INVALID_INPUT = "Entrada incorrecta. Operación no ejecutada.";
    public static final String FAILED = "Operación rechazada o no completada. Consulta la auditoría.";
    public static final String DONE = "Operación completada.";
    public static final String CANCELLED = "Operación cancelada.";
    public static final String EMPTY = "Sin resultados.";
    public static final String WARNING = "La consola utiliza la identidad autorizada del sistema operativo. No grabes ni compartas esta terminal.";
    public static final String PROMPT_FORMAT = "%s";
    public static final String LINE_FORMAT = "%s%n";
    public static final String UNKNOWN_OPTION = "Opción no válida.";

    public static final String CONTROL_CHARACTERS = "[\\p{Cc}\\p{Cf}]";
    public static final String SAFE_REPLACEMENT = "?";

    private OperatorMenuConstant() {
        // no-op
    }
}
