// Agente asistente para la gestión de medicamentos

// Verificación inicial de batería ANTES de cualquier comportamiento
!verificarBateriaInicial.

// Plan para verificar batería al iniciar
+!verificarBateriaInicial <-
    ?battery(B);
    if (B == 0) {
        .print("¡BATERÍA EN 0! Activando protocolo de emergencia");
        !solicitarBateriaAuxiliar;
    } else {
        .print("Batería inicial: ", B, " - Iniciando comportamiento normal");
        !simularComportamiento;
    }.

// Plan para manejar mensajes de recogida de medicinas del robot
+recogerMedicina(M)[source(robot)] : 
    auxiliar_ocupado | .intend(recogerMedicina(_)) | procesando_medicamento(_) <- 
    .print("Auxiliar ocupado procesando otra solicitud - rechazando ", M);
    .send(robot, tell, auxiliarOcupado(M)).

+recogerMedicina(M)[source(robot)] : 
    not auxiliar_ocupado & not .intend(recogerMedicina(_)) & not procesando_medicamento(_) <- 
    +auxiliar_ocupado;  // Marcar como ocupado inmediatamente
    +procesando_medicamento(M);  // Track específico del medicamento
    comprobarBateria(robot);
    .drop_intention(simularComportamiento);
    .print("Recibida solicitud de recogida de medicamento ", M);
    .print("Estado: Iniciando recogida de ", M);
    // Ir al gabinete y coger la medicina
    .print("Voy al gabinete de medicamentos");
    !ir_a_gabinete_robusto;
    .print("Abriendo gabinete");
    .send(robot, tell, esperarMedicamento(M));
    open(cabinet);
    .print("Cogiendo medicamento ", M, " del gabinete");
    !recogerMedicina(M).

+!recogerMedicina(M)[source(self)] <- takeMedication(auxiliar, M);
    -recogerMedicina(M);
    .print("Medicamento ", M, " recogido del gabinete");
    close(cabinet);
    .print("Gabinete cerrado, tengo el medicamento ", M);
    
    // Ir al robot y entregar la medicina
    .print("Voy a entregar la medicina al robot");
    comprobarBateria(robot);
    !ir_a_robot_robusto;
    .print("He llegado al robot para entregar la medicina");
    .print("Entregando medicamento ", M, " al robot");
    darMedicamento;
    .send(robot, tell, medicamentoEntregado(M));
    .print("Medicamento entregado con éxito al robot");
    -auxiliar_ocupado;  // Liberar flag al completar tarea
    -procesando_medicamento(M);  // Limpiar tracking específico
    // Verificar si había interrupción pendiente
    if(interrumpir_cuando_termine) {
        .print("Ejecutando limpieza pendiente por owner");
        -interrumpir_cuando_termine;
        .drop_intention(recogerMedicina(_));
        .abolish(recogerMedicina(_));
    }
    !simularComportamiento.

-!recogerMedicina(M)[source(self)] <-
    -auxiliar_ocupado;  // Liberar flag si falla la tarea
    -procesando_medicamento(M);  // Limpiar tracking específico
    // Verificar si había interrupción pendiente
    if(interrumpir_cuando_termine) {
        .print("Ejecutando limpieza pendiente por owner (tras fallo)");
        -interrumpir_cuando_termine;
        .drop_intention(recogerMedicina(_));
        .abolish(recogerMedicina(_));
    }
    +medicinaCaducada(M).
// Plan para manejar medicamentos caducados detectados por el auxiliar
+medicinaCaducada(M)[source(self)] <- 
    .drop_intention(simularComportamiento);
    .print("¡He detectado que el medicamento ", M, " está caducado!");
    .send(robot, tell, esperaMedicamentoNuevo(M));
    .print("Notificando al robot que espere mientras voy a buscar ", M, " nuevo");
    // Simular ir al pickup a por nueva medicina
    !simularRecargaMedicina(M);
    // Continuar con el proceso original después de reponer
    .print("Ahora intentaré recoger el medicamento ", M, " recién repuesto");
    // Estamos ya en el gabinete, así que podemos coger directamente la medicina
    .print("Cogiendo medicamento ", M, " del gabinete");
    open(cabinet);
    takeMedication(auxiliar, M);
    .print("Medicamento ", M, " recogido del gabinete").



// Plan para manejar solicitudes del owner para reponer medicamentos caducados
+reponerMedicinaCaducada(M)[source(owner)] <-
    .drop_intention(simularComportamiento);
    .print("Recibida solicitud del propietario para reponer ", M, " caducado");
    // Simular ir al pickup a por nueva medicina
    !simularRecargaMedicina(M);
    !simularComportamiento.

// Plan para simular la recarga de una medicina
+!simularRecargaMedicina(M) <- comprobarBateriaRepuesto;
    .print("Voy al punto de recogida a buscar ", M, " nuevo");
    !comprobarBateria(pickup);
    .print("He llegado al punto de recogida");
    .print("Recogiendo nuevo suministro de ", M);
    .wait(2000); // Simular tiempo de recogida
    .print("Suministro de ", M, " recogido, volviendo al gabinete");
    !comprobarBateria(cabinet);
    .print("He llegado al gabinete con el nuevo suministro de ", M);
    .print("Guardando ", M, " en el gabinete");
    open(cabinet);
    .wait(1000); // Simular tiempo guardando
    close(cabinet);
    .print("Medicamento ", M, " repuesto en el gabinete");
    .send(owner, tell, medicamentoRepuesto(M));
    .abolish(reponerMedicinaCaducada(M));
    .abolish(medicinaCaducada(M)).

// Plan alternativo si falla la simulación de recarga
-!simularRecargaMedicina(M) <-
    .print("Bateria insuficiente");
    !cargarBateria;
    !simularRecargaMedicina(M).

// Sistema de navegación simplificado
+!go_at(auxiliar,P)[source(self)] : at(auxiliar,P) <- 
    .abolish(intentos_nav(auxiliar,P,_));  // Limpiar contador al llegar exitosamente
    .print("He llegado a ",P).

+!go_at(auxiliar,P)[source(self)] : not at(auxiliar,P) <- 
    move_towards(P);
    !go_at(auxiliar,P).

-!go_at(auxiliar,P)[source(self)] : intentos_nav(auxiliar,P,N) & N >= 5 <- 
    .print("Demasiados intentos fallidos para llegar a ", P, " - probando reposicionamiento");
    .abolish(intentos_nav(auxiliar,P,N));
    !reposicionar_y_reintentar(P).

-!go_at(auxiliar,P)[source(self)] : intentos_nav(auxiliar,P,N) <-
    .abolish(intentos_nav(auxiliar,P,N));
    +intentos_nav(auxiliar,P,N+1);
    .print("Obstáculo encontrado (intento ", N+1, "/5) - reintentando llegar a ", P);
    .wait(500);
    !go_at(auxiliar,P).

-!go_at(auxiliar,P)[source(self)] : not intentos_nav(auxiliar,P,_) <-
    +intentos_nav(auxiliar,P,1);
    .print("Obstáculo encontrado (intento 1/5) - reintentando llegar a ", P);
    .wait(500);
    !go_at(auxiliar,P).

// Plan de reposicionamiento cuando la navegación falla consistentemente
+!reposicionar_y_reintentar(P) <-
    .print("Intentando reposicionamiento para llegar a ", P);
    // Moverse a una posición neutral primero
    !mover_a_posicion_neutral;
    .wait(1000);
    .print("Reposicionamiento completado, reintentando llegar a ", P);
    !go_at(auxiliar,P).

// Fallback si el reposicionamiento falla
-!reposicionar_y_reintentar(P) <-
    .print("Reposicionamiento fallido para ", P, " - omitiendo navegación");
    .fail.

// Plan para moverse a una posición neutral (centro del mapa)
+!mover_a_posicion_neutral <-
    .print("Moviéndose a posición neutral");
    move_towards(sofa);
    .wait(500);
    move_towards(table).

// Fallback si no puede ir a posición neutral
-!mover_a_posicion_neutral <-
    .print("No se puede mover a posición neutral - continuando").

// Plan robusto para ir al gabinete con reintentos automáticos
+!ir_a_gabinete_robusto <-
    !go_at(auxiliar, cabinet).

-!ir_a_gabinete_robusto <-
    .print("Fallo inicial al ir al gabinete - reintentando con reposicionamiento");
    !mover_a_posicion_neutral;
    .wait(500);
    !go_at(auxiliar, cabinet).

// Plan robusto para ir al robot con reintentos automáticos  
+!ir_a_robot_robusto <-
    !go_at(auxiliar, robot).

-!ir_a_robot_robusto <-
    .print("Fallo inicial al ir al robot - reintentando con reposicionamiento");
    !mover_a_posicion_neutral;
    .wait(500);
    !go_at(auxiliar, robot).

// Plan para simular el comportamiento del auxiliar
+!simularComportamiento[source(self)] <-
    .random(X);
    .wait(3000*X + 5000);  // wait for a random time
    .random([fridge, washer], Y);
    if(not .intend(go_at(auxiliar,Y))) {
        .print("Voy a patrullar ", Y);
        // Pequeño retraso aleatorio para evitar colisiones con otros agentes
        .random(Z);
        .wait(1000*Z);
        !comprobarBateria(Y);
    }
    !simularComportamiento.

// Plan para comprobar la batería antes de moverse
+!comprobarBateria(L) <-
    comprobarBateria(L);
    .print("Bateria suficiente");
    !go_at(auxiliar,L).

-!comprobarBateria(L) <-
    ?battery(B);
    if (B > 50) {
        .print("Batería alta (", B, ") pero fallo de navegación - reintentando");
        .wait(1000);
        !go_at(auxiliar,L);
    } else {
        .print("Bateria insuficiente (", B, ")");
        !cargarBateria;
        !comprobarBateria(L);
    }.

// Plan para cargar la batería
+!cargarBateria <- 
    !comprobarBateriaCargador(charger);
    puedeCargarBateria(auxiliar);
    .print("Cargando bateria");
    cargarBateria(2);
    .print("Bateria cargada");
    !simularComportamiento.

// Plan para carga parcial estratégica del auxiliar
+!cargarBateriaParcial(Objetivo)[source(self)] <-
    ?battery(B);
    ?energia_maxima(EMax);
    if (Objetivo > EMax) {
        .print("Energía deseada excede máxima - ajustando a ", EMax);
        Objetivo = EMax;
    }
    if (B >= Objetivo) {
        .print("Ya tengo suficiente energía: ", B, "/", Objetivo);
    } else {
        .print("Auxiliar: Iniciando carga parcial hacia ", Objetivo, " (tengo ", B, ")");
        !comprobarBateriaCargador(charger);
        puedeCargarBateria(auxiliar);
        cargarBateriaParcial(Objetivo);
        .print("Auxiliar: Carga parcial completada");
        // Verificar si hubo penalización
        ?cargas_parciales(CP);
        if (CP >= 3) {
            .print("¡ADVERTENCIA! Auxiliar: Máximo de cargas parciales alcanzado - capacidad reducida");
        }
    }.

// Plan para carga rápida de emergencia del auxiliar (30% de energía máxima)
+!cargaEmergencia[source(self)] <-
    ?energia_maxima(EMax);
    Objetivo = EMax * 0.3;
    .print("Auxiliar: Iniciando carga de emergencia al 30%: ", Objetivo);
    !cargarBateriaParcial(Objetivo).

// Plan para consultar estado de cargas parciales del auxiliar
+!verificarEstadoCargasParciales[source(self)] <-
    ?cargas_parciales(CP);
    ?energia_maxima(EMax);
    ?battery(B);
    .print("Auxiliar - Estado actual - Cargas parciales: ", CP, "/3, Energía: ", B, "/", EMax);
    if (CP >= 2) {
        .print("¡CUIDADO! Auxiliar: Próxima carga parcial causará penalización");
    }.

// Plan para decidir tipo de carga basado en situación del auxiliar
+!decidirTipoCarga[source(self)] : battery(B) & energia_maxima(EMax) <-
    if (B < EMax * 0.2) {
        .print("Auxiliar: Batería crítica - carga de emergencia");
        !cargaEmergencia;
    } elif (B < EMax * 0.5) {
        .print("Auxiliar: Batería baja - carga táctica al 70%");
        ObjetivoTactico = EMax * 0.7;
        !cargarBateriaParcial(ObjetivoTactico);
    } else {
        .print("Auxiliar: Batería suficiente - no necesito cargar");
    }.



-!cargarBateria <- 
    ?battery(B);
    if (B < 10) {
        .print("Batería demasiado baja - solicitando batería auxiliar al owner");
        !solicitarBateriaAuxiliar;
    }
    if (not puedeCargarBateria(auxiliar)) {
        .print("El cargador está ocupado por el robot, esperando...");
        .wait(7000);
    }.



// Plan para solicitar batería auxiliar al owner ba
+!solicitarBateriaAuxiliar <-
    .print("¡Batería en 0%! Verificando si el owner puede ayudar");
    if(ownerTomandoMedicina[source(owner)]) {
        .print("Owner está tomando medicina - Esperando a que termine...");
        .wait(3000);
        !solicitarBateriaAuxiliar;
    } else {
        .print("Owner está disponible para ayudar");
        .print("Solicitando ayuda urgente al owner");
        .send(owner, tell, robotNecesitaBateria);
        .print("Esperando que el owner me traiga la batería (puede tardar si está ocupado)...");
        .wait({+bateriaAuxiliarRecibida[source(owner)]});
        .print("¡Batería recibida! Iniciando comportamiento normal");
        !simularComportamiento;
    }.

// Plan para recibir la batería auxiliar del owner
+bateriaAuxiliarRecibida[source(owner)] <-
    .print("¡Batería auxiliar recibida del owner!");
    bateriaAuxRecibida.

// Planes para manejar el estado del owner
+ownerTomandoMedicina[source(owner)] <-
    .print("Owner está tomando medicina - no lo molestaré").

-ownerTomandoMedicina[source(owner)] <-
    .print("Owner terminó de tomar medicina - ya está disponible");
    ?battery(B);
    if (B == 0) {
        if (.intend(solicitarBateriaAuxiliar)) {
            .print("Cancelando solicitud previa y relanzando");
            .drop_intention(solicitarBateriaAuxiliar);
        }
        .print("Owner disponible y tengo batería 0 - relanzando solicitud");
        !solicitarBateriaAuxiliar;
    }.

// Plan de fallback en caso de error durante la solicitud de batería
-!solicitarBateriaAuxiliar <-
    .print("Error solicitando batería - problema crítico");
    .print("Sistema auxiliar no funcional sin batería").

// Plan para manejar la posición actual
+at(auxiliar, P)[source(percept)] <-
    .print("Auxiliar está en ", P).

// Plan para manejar la posición del propietario
+at(owner,P)[source(self)] <-
    .print("El propietario está en ", P).

// Plan para manejar la posición del gabinete
+at(cabinet,P)[source(self)] <-
    .print("El gabinete está en ", P).

// Plan para manejar la posición del robot
+at(robot, P)[source(percept)] <-
    .print("El robot está en ", P). 

+vaOwner[source(owner)] <-
    .print("Va el owner a por medicinas");
    if(not auxiliar_ocupado & not .intend(recogerMedicina(_)) & not procesando_medicamento(_)) {
        .print("Auxiliar disponible - limpiando solicitudes pendientes");
        .drop_intention(recogerMedicina(_));
        .abolish(recogerMedicina(_));
    } else {
        .print("Auxiliar ocupado procesando medicamento - no interrumpo");
        +interrumpir_cuando_termine;
    }.