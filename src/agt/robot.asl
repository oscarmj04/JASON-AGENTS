// Este robot está diseñado para gestionar la entrega de medicamentos al propietario.

// El robot tiene un inventario de medicamentos y su disponibilidad inicial es 20 unidades para cada uno.
cantidad(paracetamol,20).
cantidad(ibuprofeno,20).
cantidad(aspirina,20).
cantidad(lorazepam,20).
cantidad(fent,20).

// Actualización de disponibilidad cuando cambia el inventario
+newAvailability(M,Qtd)<--cantidad(M,_);+cantidad(M,Qtd);.abolish(newAvailability(M,Qtd)).

!esperar_pautas_iniciales.   
//!verificarEstadoCargasParciales. Se puede probar su uso al comienzo descomentando las lineas 14 y 15
//!cargarBateriaParcial(150).
/* Plans */

// Nuevo plan para esperar sincronización inicial
+!esperar_pautas_iniciales <-
    .print("Esperando pautas iniciales del owner...");
    .wait({+pautas_iniciales_completas[source(owner)]});
    .print("Pautas iniciales recibidas, iniciando comportamiento");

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

+bateriaAuxiliarRecibida[source(owner)] <-
    .print("¡Batería auxiliar recibida del owner!");
    bateriaAuxRecibida.

// Plan para recibir confirmación de pautas completas
+pautas_iniciales_completas[source(owner)] <-
    .print("Confirmación recibida: pautas iniciales completas");
    +pautas_sincronizadas.

//La simulación del robot es bastante sencilla,se desplaza a 3 posiciones.
+!simularComportamiento[source(self)]
   <- .random(X);
   .wait(3000*X + 5000);
          // wait for a random time
         .random([fridge,washer],Y);
         if(not .intend(go_at(robot,Y))){
	         .print("Voy a un sitio ",Y); 
             // Pequeño retraso aleatorio para evitar colisiones con otros agentes
             .random(Z);
             .wait(800*Z);
             !comprobarBateria(Y);    
      }
      !simularComportamiento.
// Robot comprueba en cada hora si tiene que tomar una medicina,en dicho caso entregará la lista de medicinas requerida.
+hour(H) : pautas_sincronizadas <-
	.findall(pauta(M,H,F),.belief(pauta(M,H,F)),L);
     if(not L == []){
      if(not .intend(entregarMedicina(L)) & not .belief(vaOwner)){
         .print("Hora de la medicina");
         !entregarMedicina(L);
      }
     }.

// Plan de fallback para horas antes de sincronización
+hour(H) : not pautas_sincronizadas <-
    .print("Hora ", H, " - esperando sincronización de pautas...").

// Robot lanza un plan prioritario que es llevarle las medicinas al owner.
+!entregarMedicina(L)[source(self)]<-
    .print("Voy a entregar las medicinas");
    !bring(owner,L).

// Sistema de navegación simplificado
+!go_at(robot,P)[source(self)] : at(robot,P) <- 
    .abolish(intentos_nav(robot,P,_));  // Limpiar contador al llegar exitosamente
    .print("He llegado a ",P).

+!go_at(robot,P)[source(self)] : not at(robot,P) <- 
    move_towards(P);
    !go_at(robot,P).

-!go_at(robot,P)[source(self)] : intentos_nav(robot,P,N) & N >= 5 <- 
    .print("Demasiados intentos fallidos para llegar a ", P, " - probando reposicionamiento");
    .abolish(intentos_nav(robot,P,N));
    !reposicionar_y_reintentar_robot(P).

-!go_at(robot,P)[source(self)] : intentos_nav(robot,P,N) <-
    .abolish(intentos_nav(robot,P,N));
    +intentos_nav(robot,P,N+1);
    .print("Obstáculo encontrado (intento ", N+1, "/5) - reintentando llegar a ", P);
    .wait(500);
    !go_at(robot,P).

-!go_at(robot,P)[source(self)] : not intentos_nav(robot,P,_) <-
    +intentos_nav(robot,P,1);
    .print("Obstáculo encontrado (intento 1/5) - reintentando llegar a ", P);
    .wait(500);
    !go_at(robot,P).

// Plan de reposicionamiento para el robot cuando la navegación falla consistentemente
+!reposicionar_y_reintentar_robot(P) <-
    .print("Robot: Intentando reposicionamiento para llegar a ", P);
    !mover_a_posicion_neutral_robot;
    .wait(1000);
    .print("Robot: Reposicionamiento completado, reintentando llegar a ", P);
    !go_at(robot,P).

// Fallback si el reposicionamiento falla
-!reposicionar_y_reintentar_robot(P) <-
    .print("Robot: Reposicionamiento fallido para ", P, " - omitiendo navegación");
    .fail.

// Plan para el robot para moverse a una posición neutral
+!mover_a_posicion_neutral_robot <-
    .print("Robot: Moviéndose a posición neutral");
    move_towards(table);
    .wait(500);
    move_towards(fridge).

// Fallback si el robot no puede ir a posición neutral
-!mover_a_posicion_neutral_robot <-
    .print("Robot: No se puede mover a posición neutral - continuando").

// Manejo cuando el propietario solicita apartarse - VERSION MEJORADA
+aparta[source(owner)] <- 
    .print("Debo apartarme del owner");
    !apartarse_del_owner;
    -aparta.

// Plan robusto para apartarse cuando el owner lo solicita
+!apartarse_del_owner <-
    .print("Robot: Moviéndome para despejar el camino al owner");
    !mover_a_posicion_neutral_robot;
    .wait(1500).  // Dar tiempo suficiente para que el owner pase

// Si no puede apartarse, al menos intentar moverse a cualquier lado
-!apartarse_del_owner <-
    .print("Robot: No puedo reposicionarme correctamente, moviéndome aleatoriamente");
    .random([fridge, table, sofa], Pos);
    move_towards(Pos);
    .wait(1000).

// Actualización de pautas después de la toma de medicamentos
+!resetearPauta(M)[source(self)] : pauta(M,H,F) <- 
    .abolish(pauta(M,H,F));
    if(H+F >= 24){
        Y = H+F-24;
    } else {
        Y = H+F;
    }
    +pauta(M,Y,F);
    .send(owner,tell,pauta(M,Y,F));
    .print("Próxima dosis de ", M, " a las ", Y, " horas").

// Plan para reducir las cantidades de medicamentos
+!reducirCantidad(M)[source(self)] : cantidad(M,H) <- 
    .abolish(cantidad(M,H)); 
    if(H-1 == 0){
        +cantidad(M,20);
        .print("Reiniciado a 20 el medicamento: ", M);
    }else{
    +cantidad(M,H-1);
    .print("Quedan ", H-1, " unidades de ", M)
    }.

// Manejo de la entrega de medicamento del auxiliar
+medicamentoEntregado(M)[source(auxiliar)] <- 
    -medicamento_solicitado(M);  // Limpiar flag al recibir
    .print("Medicamento ", M, " recibido del auxiliar");
    .send(owner, achieve, considerarEsperar(medicacion(M)));
    !medicamentoRecibido(M).

// Plan para solicitar un medicamento al auxiliar
+!solicitarMedicamento(M)[source(self)] : not medicamento_solicitado(M) <-
    +medicamento_solicitado(M);  // Marcar como solicitado
    .print("Solicitando medicamento ", M, " al auxiliar");
    .abolish(medicamentoRecibido(M));
    .send(auxiliar, tell, recogerMedicina(M));
    .print("Esperando a que el auxiliar recoja ", M, " y me lo traiga").

// Plan para cuando ya está solicitado - no hacer nada
+!solicitarMedicamento(M)[source(self)] : medicamento_solicitado(M) <-
    .print("Medicamento ", M, " ya está solicitado - esperando entrega").

// Plan para manejar cuando el auxiliar está ocupado
+auxiliarOcupado(M)[source(auxiliar)] <-
    -medicamento_solicitado(M);  // Limpiar flag para permitir reintento
    .print("Auxiliar ocupado con otro medicamento - esperaré para ", M);
    .wait(2000);  // Esperar 2 segundos
    !solicitarMedicamento(M).  // Reintentar solicitud

// Plan para esperar la entrega de un medicamento
+!medicamentoRecibido(M)[source(self)] <-
    .print("¡Medicamento ", M, " recibido correctamente del auxiliar!");
    // Si llegamos aquí, tenemos el medicamento
    !reducirCantidad(M);
            // Entrega del medicamento al propietario
            !comprobarBateria(owner);
            
            // Usar un subplan para manejar la entrega (que puede fallar)
            !entregarMedicamentoAlOwner(M);
        
        
        .send(owner, achieve, reanudarActividad);
        .send(owner, untell, medicinaEnCamino);
      !simularComportamiento.

// Plan para entregar un medicamento específico al owner
+!entregarMedicamentoAlOwner(M)[source(self)] <-
    .print("Le he dado ", M);
    handInMedicamento(M);
    !resetearPauta(M).

// Plan para manejar fallos en la entrega de un medicamento específico
-!entregarMedicamentoAlOwner(M)[source(self)] <-
    .print("Error al entregar ", M, ", pero continuamos");
    !resetearPauta(M).

// Plan atómico para entregar medicamentos
+!bring(owner,L)[source(self)]
   <- comprobarBateriaAuxiliar;
      if(not at(owner,cabinet) & not .intend(comprueba(L))){
        .send(owner,tell,medicinaEnCamino);
        .print("Espero por las medicinas del auxiliar");
        .drop_intention(simularComportamiento);
        for(.member(pauta(M,H,F),L))
        {
            // Proceso de obtención del medicamento a través del auxiliar
            !solicitarMedicamento(M);
            .wait(800);  // Pausa entre solicitudes para evitar saturación
            //!esperarMedicamento(M);
        }
        }.


// Manejo de fallos en la entrega de medicamentos
-!bring(owner,L)[source(self)] <- 
    .print("Auxiliar no tiene bateria");
    if(not at(owner,cabinet) & not .belief(comprobarConsumo(_))){
        .drop_intention(simularComportamiento);
        .send(owner, achieve, considerarEsperar(emergenciaMedicacion));
        !comprobarBateriaAuxNoPuede;
        open(cabinet);
        for(.member(pauta(M,H,F),L))
        {
            takeMedication(robot,M);
            !reducirCantidad(M);
            .print("He cogido ", M);
        };
        close(cabinet);
        !comprobarBateria(owner);
        for(.member(pauta(M,H,F),L))
        {
            .print("Le he dado ", M);
            handInMedicamento(M);
            !resetearPauta(M);
        }
        .send(owner, achieve, reanudarActividad);
    }
    !simularComportamiento.


-!bring(owner,L)[source(self)] <-
    .print("Yo tampoco tengo bateria");
    .print("Que vaya el owner");
    !cargarBateria;
    .send(owner, achieve, reanudarActividad);
    .send(owner, untell, espera);
    .send(owner, achieve, tomaMedicina(L)).

+!comprobarConsumo(M)[source(self)] : cantidad(M,H) <- 
    open(cabinet);
    !comprobar(M,H);
    .abolish(comprobarConsumo(M)).

+!comprobar(M,H)[source(self)] <- 
    comprobarConsumo(M,H);
    .print("Es verdad que ha cogido ",M);
    !reducirCantidad(M);
    !resetearPauta(M);
    close(cabinet);
    reducirBateria(0,3).

// Plan alternativo: verificar si era la última medicina y se reabastecío automáticamente
-!comprobar(M,H)[source(self)] : H == 1 <-
    .print("Era la última medicina de ", M, " - verificando si fue consumida");
    verificarUltimaMedicinaConsumida;
    .print("Owner SÍ tomó la última medicina de ", M);
    !reducirCantidad(M);
    !resetearPauta(M);
    close(cabinet);
    reducirBateria(0,3).

// Manejo cuando el propietario no ha tomado el medicamento
-!comprobar(M,H)[source(self)] <- 
    .print("No ha cogido ",M,"!");
    .print("Voy a llevarle el medicamento al owner");
    reducirBateria(0,1);
    !llevar(owner,M).

// Plan para verificar y reponer medicamentos
@comprueba[atomic]
+!comprueba(L) <- 
    .drop_intention(simularComportamiento);
    !comprobarBateria(cabinet);
    .wait(200);
    .findall(M,.belief(comprobarConsumo(M)),X);
    for(.member(M,X)) {
        .print("Compruebo el consumo de ",M);
        !comprobarConsumo(M);
        
    }
    .abolish(comprobarConsumo(M));
    .drop_intention(comprueba(L));
    !simularComportamiento;
    !reponer.

// Plan para reponer medicamentos cuando se agotan
+!reponer <- 
    .print("Verificando inventario de medicamentos");
    .findall(M,.belief(pauta(M,_,_)) & cantidad(M,0),L);
    if(not L == []) {
        .print("Necesitamos reponer estas medicinas: ", L);
        // Reposición manual (sin robot auxiliar)
        for(.member(M,L)) {
            +cantidad(M,20);
            .print("Reponiendo ", M, ": ahora hay 20 unidades");
        }
        reducirBateria(0,1);
    }.

// Owner le indica al robot la nueva pauta de medicinas
+nuevaPauta(M,H,F)[source(owner)] <- 
    .abolish(pauta(M,_,_));
    +pauta(M,H,F);
    .abolish(nuevaPauta(M,H,F));
    .print("Actualizada pauta de ", M, " para las ", H, " horas").
    

@recibir[atomic]
+!recibir(L)<-
		 .send(owner,tell,espera);
         for(.member(pauta(M,H,F),L))
         {
		 	!reducirCantidad(M);
		 	.print("Le he dado ", M);
            handInMedicamento(M);
			!resetearPauta(M);
         }
		 !reponer.

// Plan para manejar notificaciones de medicamentos caducados
+esperaMedicamentoNuevo(M)[source(auxiliar)] <-
    .print("El auxiliar me informa que ", M, " está caducado");
    .print("Esperando a que el auxiliar reponga el medicamento ", M);
    .wait({+medicamentoEntregado(M)});
    .print("El auxiliar ha repuesto y entregado el medicamento ", M).

// Plan para comprobar la batería antes de moverse
+!comprobarBateria(L) <-
    comprobarBateria(L);
    .print("Bateria suficiente");
    !go_at(robot,L).

-!comprobarBateria(L) <-
    .print("Bateria insuficiente");
    !cargarBateria;
    !comprobarBateria(L).

// Plan para cargar la batería

// Plan para cargar la batería
+!cargarBateria <- 
    !comprobarBateria(charger);
    puedeCargarBateria(robot);
    .print("Cargando bateria");
    cargarBateria(2);
    .print("Bateria cargada");
    !simularComportamiento.

// Plan para carga parcial estratégica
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
        .print("Iniciando carga parcial hacia ", Objetivo, " (tengo ", B, ")");
        !comprobarBateria(charger);
        puedeCargarBateria(robot);
        cargarBateriaParcial(Objetivo);
        .print("Carga parcial completada");
        // Verificar si hubo penalización
        ?cargas_parciales(CP);
        if (CP >= 3) {
            .print("¡ADVERTENCIA! Máximo de cargas parciales alcanzado - capacidad reducida");
        }
    }.

// Plan para carga rápida de emergencia (30% de energía máxima)
+!cargaEmergencia[source(self)] <-
    ?energia_maxima(EMax);
    Objetivo = EMax * 0.3;
    .print("Iniciando carga de emergencia al 30%: ", Objetivo);
    !cargarBateriaParcial(Objetivo).

// Plan para consultar estado de cargas parciales
+!verificarEstadoCargasParciales[source(self)] <-
    ?cargas_parciales(CP);
    ?energia_maxima(EMax);
    ?battery(B);
    .print("Estado actual - Cargas parciales: ", CP, "/3, Energía: ", B, "/", EMax);
    if (CP >= 2) {
        .print("¡CUIDADO! Próxima carga parcial causará penalización");
    }.

// Plan para decidir tipo de carga basado en situación
+!decidirTipoCarga[source(self)] : battery(B) & energia_maxima(EMax) <-
    if (B < EMax * 0.2) {
        .print("Batería crítica - carga de emergencia");
        !cargaEmergencia;
    } elif (B < EMax * 0.5) {
        .print("Batería baja - carga táctica al 70%");
        ObjetivoTactico = EMax * 0.7;
        !cargarBateriaParcial(ObjetivoTactico);
    } else {
        .print("Batería suficiente - no necesito cargar");
    }.



-!cargarBateria <- 
    ?battery(B);
    if (B < 10) {
        .print("Batería demasiado baja - solicitando batería auxiliar al owner");
        !solicitarBateriaAuxiliar;
    }
    if (not puedeCargarBateria(robot)) {
        .print("El cargador está ocupado por el robot, esperando...");
        .wait(7000);
    }.

+!llevar(owner, M)[source(self)] <- !comprobarBateria(owner);
    .drop_intention(simularComportamiento);
    .send(owner, achieve, considerarEsperar(entregaDirecta(M)));
    takeMedication(robot, M);
    !reducirCantidad(M);
    .print("He cogido ", M);
    close(cabinet);
    !go_at(robot, owner);
    .print("Le he dado ", M);
    handInMedicamento(M);
    !resetearPauta(M);
    .send(owner, achieve, reanudarActividad);
    .abolish(comprobarConsumo(M));
    !simularComportamiento.

+vaOwner[source(owner)] <-
    .print("Va el owner a por medicinas");
    .drop_intention(bring(owner,_));
    .drop_intention(simularComportamiento).

// NUEVOS PLANES: Manejo de respuestas del owner

// Plan para cuando el owner está durmiendo
+ownerDurmiendo[source(owner)] <-
    .print("Owner está durmiendo - postergaré la entrega");
    .send(owner, achieve, programarDespertar(medicacion));
    +entregaPendiente(durmiendo).

// Plan para cuando el owner está en emergencia
+ownerEnEmergencia[source(owner)] <-
    .print("Owner en emergencia de batería - esperaré");
    +entregaPendiente(emergencia).

// Plan para cuando el owner dice que lo busque en su ubicación
+buscarmeEnMiUbicacion[source(owner)] <-
    .print("Owner no puede esperar - iré a buscarlo");
    !buscarOwnerEnSuUbicacion.

// Plan para buscar al owner activamente
+!buscarOwnerEnSuUbicacion <-
    .print("Buscando al owner en su ubicación actual");
    !comprobarBateria(owner);
    .print("Yendo hacia el owner para entrega directa").

// Plan para reintentar entrega cuando termine emergencia
+!esperarFinEmergencia <-
    .print("Esperando a que termine la emergencia del owner");
    .wait(5000);
    if(entregaPendiente(emergencia)) {
        .print("Reintentando entrega después de emergencia");
        -entregaPendiente(emergencia);
        // Reintentar proceso de entrega
    }.

// Plan para cuando owner dice que puede atender más tarde
+!buscarMasTarde <-
    .print("Owner no disponible ahora - programando reintento");
    .wait(10000);
    if(entregaPendiente(durmiendo)) {
        .print("Reintentando entrega - owner debería estar disponible");
        -entregaPendiente(durmiendo);
        // Reintentar proceso de entrega
    }.

+!comprobarBateriaAuxNoPuede <-
    .print("Comprobando batería para todo el proceso de recogida");
    comprobarBateria(cabinet);
    comprobarBateria(owner);
    comprobarBateria(charger);
    .print("Batería suficiente para todo el proceso").

+!comprobarBateriaAuxNoPuede <-
    .print("Batería insuficiente para el proceso completo");
    .fail.

-!comprobarBateriaAuxNoPuede <-
    .print("Error al comprobar batería, intentando cargar");
    !cargarBateria;
    !comprobarBateriaAuxNoPuede.
// Manejo de fallos en la entrega de medicamentos