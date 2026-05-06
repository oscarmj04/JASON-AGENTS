//Codigo para el funcionamiento del agente Owner

// Plan para manejar solicitud de batería del auxiliar
+robotNecesitaBateria[source(auxiliar)] <- 
    if(.intend(tomarMedicina(_)) | .intend(tomar(_,_))) {
        .print("Auxiliar necesita batería - pero primero debo tomar mi medicina");
        +bateriaAuxiliarPendiente;
        -auxiliarNecesitaBateria[source(auxiliar)];
    } else {
        .print("Auxiliar necesita batería - voy a ayudar");
        !ayudarConBateria(auxiliar);
    }.

+robotNecesitaBateria[source(robot)] <- 
    if(.intend(tomarMedicina(_)) | .intend(tomar(_,_))) {
        .print("Auxiliar necesita batería - pero primero debo tomar mi medicina");
        +bateriaAuxiliarPendiente;
        -auxiliarNecesitaBateria[source(robot)];
    } else {
        .print("Auxiliar necesita batería - voy a ayudar");
        !ayudarConBateria(robot);
    }.

!inicializar_sistema.
//Pautas de los medicamentos,es decir,horarios y frecuencia de toma.
pauta(paracetamol,10,6).
pauta(ibuprofeno,12,6).
pauta(lorazepam,22,23).
pauta(aspirina,17,8).
pauta(fent,15,2).


//El robot es quien controla los horarios,es decir,actualiza tras una consumicion,por lo tanto debe indicarle al owner la nueva hora.
+pauta(M,H,F)[source(robot)] <- .abolish(pauta(M,H-F,_)).
// Nuevo plan de inicialización con sincronización
+!inicializar_sistema <-
    !pauta_medicamentos;
    .wait(200); // Pequeña pausa para asegurar que robot reciba todo
    .send(robot, tell, pautas_iniciales_completas);
    !simularComportamiento.

+!pauta_medicamentos 
   <- .findall(pauta(A,B,C),.belief(pauta(A,B,C)),L);
   	  for(.member(I,L))
	  {
	  	.send(robot,tell,I);
	  }.

//Owner va por las medicinas,por tanto suspende su comportamiento.
//@tomarMedicina[atomic]
+!tomarMedicina(L)[source(self)]<-
   if(.intend(simularComportamiento)){
      .drop_intention(simularComportamiento);
   }
   // Informar al auxiliar que estoy tomando medicina
   .send(auxiliar, tell, ownerTomandoMedicina);
   !tomar(owner,L);
   // Informar al auxiliar que terminé de tomar medicina
   .send(auxiliar, untell, ownerTomandoMedicina);
   // Verificar si hay batería auxiliar pendiente
   if(bateriaAuxiliarPendiente) {
       .print("Medicina tomada - ahora voy a ayudar al auxiliar con la batería");
       -bateriaAuxiliarPendiente;
       !ayudarConBateria(Agente);
   } else {
       !simularComportamiento;
   }.

//Cuando el robot le da las medicinas en la mano,le pide al owner que se quede quieto.
// DEPRECATED: Reemplazado por sistema de decisión autónoma
// +espera - ya no se usa, robot ahora solicita cooperación



//Owner cambia las pautas,para ello utiliza números aleatorios e informa al robot.
+!cambiarPauta(T)
	<-.findall(pauta(M,H,F),.belief(pauta(M,H,F)),L);
		.print("Reseteando medicinas:");
		for(.member(pauta(M,H,F),L))
		{
			if(not H==T)
			{
				.random([0,1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16,17,18,19,20,21,22,23],X);
				if(not X==T)
				{
					.abolish(pauta(M,H,F));
					.print("Nueva pauta:[",M,",",X,",",F,"]");
					+pauta(M,X,F);
					.send(robot,tell,nuevaPauta(M,X,F));
				}
			}
		}.

//Cuando es de noche,el owner se va a dormir y suspende su simulación de comportamiento.El owner tambien reetearía las pautas.	


//Simulamos comportamiento,utilizamos la aleatoriedad para distribuirlo en 3 casos:1)Moverse a elementos actuables2)Sentarse3)Siesta.
+!simularComportamiento[source(self)] : not durmiendo & not esperandoJuntoAlGabinete & not cooperandoConRobot(_)
   <- .random(X); .wait(3000*X + 5000); // wait for a random time
     if(X < 0.5){
      .random([fridge,washer],Y);
      .print("Voy a un sitio ",Y);
      !go_at(owner,Y);
     }
     elif(X < 0.7){
      .random([chair1,chair2,chair3,chair4,sofa],Y);
      .print("Voy a sentarme en",Y);
      !go_at(owner,Y);
	  //sit(Y);
	  .print("Me siento");
     }else{
      .random([bed1,bed2,bed3],Y);
      .print("Voy a echarme una siesta en");
      !go_at(owner,Y);
	  .print("Me acuesto");
     }
     !simularComportamiento.

// Plan para cuando el owner está cooperando - no hace comportamiento normal
+!simularComportamiento[source(self)] : cooperandoConRobot(Tipo) <-
    .print("Estoy cooperando con el robot en: ", Tipo, " - esperando...");
    .wait(2000);
    !simularComportamiento.

// Plan para cuando el owner está esperando entrega - se queda quieto

//El owner si es hora de la pauta,tiene una probabilidad A(P(A)=0.2) de ir por la pauta.
+hour(H) : dia<-
   .random(X);
   if(X < 0.5){
      .findall(pauta(M,H,F),.belief(pauta(M,H,F)),L);
      if(not L == []){
      if(not .intend(tomarMedicina(L)) & not cooperandoConRobot(_) & not medicinaEnCamino & not .intend(ayudarConBateria(_))){
         .print("Voy a por medicinas");
         .send(robot, tell, vaOwner);
         .send(auxiliar, tell, vaOwner);
         .print(L);
         !tomarMedicina(L);
      }
     }
   }.

+noche : not durmiendo & hour(T) <-
	if(.intend(simularComportamiento))
	{
		.drop_intention(simularComportamiento);
	};
	//Cambiamos pautas
	!cambiarPauta(T);
    .random([bed3,bed2,bed1],Y);
	.print("Es de noche, voy a dormir a ",Y);
	!go_at(owner,Y);
    +durmiendo.

//Al ser de dia el owner se despierta.
+dia : durmiendo
<-	-durmiendo;
	.print("He despertado");
	!simularComportamiento.
// NUEVO SISTEMA: Owner toma decisiones autónomas basadas en contexto

// Plan para considerar solicitud de espera del robot
+!considerarEsperar(TipoSolicitud)[source(robot)] : not durmiendo & not .intend(ayudarConBateria(_)) <-
    .print("Robot solicita considerar espera para: ", TipoSolicitud);
    .random(DecisionProb);
    if (DecisionProb < 0.8) {  // 80% acepta cooperar
        .print("Acepto cooperar - pausando mi actividad");
        if(.intend(simularComportamiento)){
            .drop_intention(simularComportamiento);
        }
        if(.intend(tomarMedicina(_))){
            .drop_intention(tomarMedicina(_));
        }
        +cooperandoConRobot(TipoSolicitud);
    } else {
        .print("Estoy ocupado, robot debe buscarme");
        .send(robot, tell, buscarmeEnMiUbicacion);
    }.

// Plan para cuando está durmiendo - rechaza interrupciones
+!considerarEsperar(TipoSolicitud)[source(robot)] : durmiendo <-
    .print("Estoy durmiendo - no puedo atender ahora");
    .send(robot, tell, ownerDurmiendo);
    .send(robot, achieve, buscarMasTarde).

// Plan para cuando está ayudando con batería - prioridad
+!considerarEsperar(TipoSolicitud)[source(robot)] : .intend(ayudarConBateria(_)) <-
    .print("Estoy en emergencia de batería - el robot debe esperar");
    .send(robot, tell, ownerEnEmergencia);
    .send(robot, achieve, esperarFinEmergencia).


// Plan para reanudar actividad
+!reanudarActividad[source(robot)] : cooperandoConRobot(Tipo) <-
    .print("Robot terminó - reanudo mi actividad");
    -cooperandoConRobot(Tipo);
    if(not durmiendo & not esperandoJuntoAlGabinete & not .intend(ayudarConBateria(_))) {
        !simularComportamiento;
    }.

// Plan para reanudar actividad cuando no está cooperando
+!reanudarActividad[source(robot)] : not cooperandoConRobot(_) <-
    .print("Robot solicita reanudar - pero no estaba cooperando").

//Desplazamiento,la coregla -go_at,sirve para indicar que no hay camino,en nuestro mundo significa que hay un agente delante por lo que a través de prioridades le pide apartar.
+!go_at(owner,P)[source(self)] : at(owner,P) <- 
    .abolish(intentos_nav(owner,P,_));  // Limpiar contador al llegar exitosamente
    .print("He llegado a ",P).
+!go_at(owner,P)[source(self)] : not at(owner,P)
  <- move_towards(P);
     !go_at(owner,P).
-!go_at(owner,P)[source(self)] : intentos_nav(owner,P,N) & N >= 3 <- 
    .print("No puedo llegar a ", P, " después de 3 intentos - probando reposicionamiento");
    .abolish(intentos_nav(owner,P,N));
    !reposicionar_y_reintentar_owner(P).

-!go_at(owner,P)[source(self)] : intentos_nav(owner,P,N) <-
    .abolish(intentos_nav(owner,P,N));
    +intentos_nav(owner,P,N+1);
    .print("Obstáculo encontrado (intento ", N+1, "/3) - pidiendo al robot que se aparte");
    .send(robot,tell,aparta);
    .wait(1000);  // Dar tiempo al robot para moverse
    !go_at(owner,P).

-!go_at(owner,P)[source(self)] : not intentos_nav(owner,P,_) <-
    +intentos_nav(owner,P,1);
    .print("Obstáculo encontrado (intento 1/3) - pidiendo al robot que se aparte");
    .send(robot,tell,aparta);
    .wait(1000);  // Dar tiempo al robot para moverse
    !go_at(owner,P).

// Plan de reposicionamiento para el owner cuando la navegación falla consistentemente
+!reposicionar_y_reintentar_owner(P) <-
    .print("Owner: Intentando reposicionamiento para llegar a ", P);
    !mover_a_posicion_neutral_owner;
    .wait(2000);  // Esperar más tiempo para que se despejen obstáculos
    .print("Owner: Reposicionamiento completado, reintentando llegar a ", P);
    !go_at(owner,P).

// Fallback si el reposicionamiento falla
-!reposicionar_y_reintentar_owner(P) <-
    .print("Owner: Reposicionamiento fallido para ", P, " - permanezco aquí");
    .fail.

// Plan para el owner para moverse a una posición neutral  
+!mover_a_posicion_neutral_owner <-
    .print("Owner: Moviéndose a posición neutral");
    move_towards(sofa);
    .wait(800);
    move_towards(chair1).

// Fallback si el owner no puede ir a posición neutral
-!mover_a_posicion_neutral_owner <-
    .print("Owner: No se puede mover a posición neutral - continuando").

//Owner tiene medicina en la mano y procede a consumirla.
+has(owner,A) : true
   	<- .send(auxiliar, tell, ownerTomandoMedicina);
   	   !consume(A);
   	   .send(auxiliar, untell, ownerTomandoMedicina);
   	   // Verificar si hay batería auxiliar pendiente después de tomar medicina
   	   if(bateriaAuxiliarPendiente) {
   	       .print("Medicina tomada - ahora voy a ayudar al auxiliar con la batería");
   	       -bateriaAuxiliarPendiente;
   	       !ayudarConBateria(Agente);
   	   } elif(auxiliarNecesitaBateria[source(auxiliar)] & auxiliarNecesitaBateria[source(robot)]) {
   	       .print("Medicina tomada - tengo solicitud de batería pendiente, voy a ayudar");
   	       !ayudarConBateria(Agente);
   	   }.

//Consumición de la medicina.
+!consume(A)[source(self)] : not .intend(consume(A))
   <- 
   .print("Voy a tomar ",A);
   consume(A);
   //.wait(2000);
   .print("He tomado ",A).

// Plan para manejar medicamentos caducados detectados por el owner
+medicinaCaducada(M)[source(percept)] <-
    .print("¡He detectado que el medicamento ", M, " está caducado!");
    .print("Solicitando al auxiliar que reponga el medicamento");
    .send(auxiliar, tell, reponerMedicinaCaducada(M));
    +esperandoReposicion(M);
    +esperandoJuntoAlGabinete;
    // Si está en plan de simular comportamiento, detenlo para esperar
    if(.intend(simularComportamiento)){
        .drop_intention(simularComportamiento);
    }
    .print("Esperando junto al gabinete a que el auxiliar reponga el medicamento").

// Plan para cuando el auxiliar ha repuesto un medicamento
+medicamentoRepuesto(M)[source(auxiliar)] <-
    .print("El auxiliar ha repuesto el medicamento ", M);
    -esperandoReposicion(M);
    -medicinaCaducada(M)[source(percept)];
    .print("Ahora puedo tomar el medicamento ", M);
    // El owner ya está en el gabinete, simplemente toma el medicamento
    open(cabinet);
    takeMedication(owner, M);
    .print("He cogido la medicina ", M);
    .send(robot, achieve, comprobarConsumo(M));
    handInMedicamento(M);
    close(cabinet);
    -esperandoJuntoAlGabinete;
    !simularComportamiento.

// Plan para cuando el robot trae la medicina repuesta
+medicamentoEntregado(M)[source(robot)] <-
    .print("El robot me ha entregado el medicamento repuesto ", M);
    // Consumir el medicamento inmediatamente
    !consume(M);
    .print("He tomado el medicamento repuesto ", M).

// Plan de fallo para cuando takeMedication falla debido a medicina caducada
-!tomar(owner,L)[error(action_failed)] <-
    .print("No se pudo completar la toma de medicación debido a un fallo");
    close(cabinet).

// Finalización completa del plan de tomar medicamentos

+!tomar(owner,L)[source(self)]
   <- !go_at(owner,cabinet);
      .random(X);
      if(not at(robot,cabinet) & not quieto & X < 0.7){
         open(cabinet);
		 //.send(robot,achieve,comprueba(L));
         for(.member(pauta(M,H,F),L))
         {
            .abolish(pauta(M,H,F));
      	   takeMedication(owner,M);
            .print("He cogido la medicina ", M);
             .send(robot,tell,comprobarConsumo(M));
            
            handInMedicamento(M);
         }
         close(cabinet);
         
      }else{
         open(cabinet);
		 //.send(robot,achieve,comprueba(L));
         for(.member(pauta(M,H,F),L))
         {
            .abolish(pauta(M,H,F));
            .print("He cogido la medicina (MINTIENDO)", M);
            .send(robot,tell,comprobarConsumo(M));
           
         }
         close(cabinet);
      }
      .send(robot,untell,vaOwner);
      .send(auxiliar,untell,vaOwner);
      .send(robot,achieve,comprueba(L)).
// Plan simple para ayudar con batería (auxiliar ya coordinó disponibilidad)
+!ayudarConBateria(Agente) <-
    // SUSPENDER comportamiento normal durante emergencia
    if(.intend(simularComportamiento)) {
        .drop_intention(simularComportamiento);
        .print("Suspendiendo comportamiento normal para emergencia de batería");
    }
    // Proceso directo - auxiliar ya esperó que estuviera disponible
    .print("Voy al punto de baterías auxiliares");
    !go_at(owner, bateriasAux);
    .print("Recogiendo batería auxiliar");
    giveBateriaAux;
    .print("Voy donde está el ", Agente);
    !go_at(owner, Agente);
    .print("Entregando batería auxiliar");
    .send(Agente, tell, bateriaAuxiliarRecibida);
    .print("Batería entregada a ", Agente, " - Emergencia resuelta");
    -robotNecesitaBateria[source(Agente)];
    // Reanudar actividad normal si no estoy en algo específico
    if(not durmiendo & not esperandoJuntoAlGabinete) {
        !simularComportamiento;
    }.





// Si está esperando junto al gabinete, se queda ahí
+!simularComportamiento[source(self)] : esperandoJuntoAlGabinete <-
    .print("Sigo esperando junto al gabinete a que se repongan los medicamentos");
    .wait(5000);
    !simularComportamiento.