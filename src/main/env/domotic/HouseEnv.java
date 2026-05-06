package domotic;

import jason.asSyntax.*;
import jason.environment.Environment;
import jason.environment.grid.Location;
import java.util.logging.Logger;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import javax.swing.JFrame;

public class HouseEnv extends Environment implements CalendarListener {

    // common literals
    public static final Literal of   = Literal.parseLiteral("open(fridge)");
    public static final Literal clf  = Literal.parseLiteral("close(fridge)");
    public static final Literal gb   = Literal.parseLiteral("get(medicamento)");
    public static final Literal hb   = Literal.parseLiteral("hand_in(medicamento)");
    public static final Literal hob  = Literal.parseLiteral("has(owner,medicamento)");

    public static final Literal af   = Literal.parseLiteral("at(robot,fridge)");
    public static final Literal ao   = Literal.parseLiteral("at(robot,owner)");
	
    public static final Literal oaf  = Literal.parseLiteral("at(owner,fridge)");
    public static final Literal oac1 = Literal.parseLiteral("at(owner,chair1)");
    public static final Literal oac2 = Literal.parseLiteral("at(owner,chair2)");
    public static final Literal oac3 = Literal.parseLiteral("at(owner,chair3)");
    public static final Literal oac4 = Literal.parseLiteral("at(owner,chair4)");
    public static final Literal oasf = Literal.parseLiteral("at(owner,sofa)");
    public static final Literal oab = Literal.parseLiteral("at(owner,bateriasAux)");

    // Literales para el gabinete de medicamentos (renombrado a cabinet para compatibilidad)
    public static final Literal ac = Literal.parseLiteral("at(robot,cabinet)");
    public static final Literal oac = Literal.parseLiteral("at(owner,cabinet)");
    public static final Literal oc = Literal.parseLiteral("open(cabinet)");
    public static final Literal clc = Literal.parseLiteral("close(cabinet)");
    
    // Literales para el punto de recogida
    public static final Literal ap = Literal.parseLiteral("at(auxiliar,pickup)");
    public static final Literal oap = Literal.parseLiteral("at(owner,pickup)");
    public static final Literal next_to_p_robot = Literal.parseLiteral("next_to(robot,pickup)");
    public static final Literal next_to_p_owner = Literal.parseLiteral("next_to(owner,pickup)");
    public static final Literal next_to_p_auxiliar = Literal.parseLiteral("next_to(auxiliar,pickup)");
    
    // Literales para ubicaciones adicionales
    public static final Literal ar = Literal.parseLiteral("at(robot,retrete)");
    public static final Literal or = Literal.parseLiteral("at(owner,retrete)");
    public static final Literal aw = Literal.parseLiteral("at(robot,washer)");
    public static final Literal oaw = Literal.parseLiteral("at(owner,washer)");
    public static final Literal oab1 = Literal.parseLiteral("at(owner,bed1)");
    public static final Literal oab2 = Literal.parseLiteral("at(owner,bed2)");
    public static final Literal oab3 = Literal.parseLiteral("at(owner,bed3)");
    
    // Literales para puertas
    public static final Literal adbat1 = Literal.parseLiteral("at(robot,lDoorBath1)");
    public static final Literal adbat2 = Literal.parseLiteral("at(robot,lDoorBath2)");
    public static final Literal adb1 = Literal.parseLiteral("at(robot,lDoorBed1)");
    public static final Literal adb2 = Literal.parseLiteral("at(robot,lDoorBed2)");
    public static final Literal adb3 = Literal.parseLiteral("at(robot,lDoorBed3)");
    public static final Literal adk1 = Literal.parseLiteral("at(robot,lDoorKit1)");
    public static final Literal adk2 = Literal.parseLiteral("at(robot,lDoorKit2)");
    public static final Literal ads1 = Literal.parseLiteral("at(robot,lDoorSal1)");
    public static final Literal ads2 = Literal.parseLiteral("at(robot,lDoorSal2)");
    public static final Literal adh = Literal.parseLiteral("at(robot,lDoorHome)");

    // Literales para estar exactamente al lado del gabinete
    public static final Literal next_to_c_robot = Literal.parseLiteral("next_to(robot,cabinet)");
    public static final Literal next_to_c_owner = Literal.parseLiteral("next_to(owner,cabinet)");

    // Literal para cuando los agentes están uno al lado del otro
    public static final Literal next_to_each_other = Literal.parseLiteral("next_to(robot,owner)");
    public static final Literal next_to_owner_robot = Literal.parseLiteral("next_to(owner,robot)");
    public static final Literal next_to_auxiliar = Literal.parseLiteral("next_to(owner,auxiliar)");

    // Literales para el cargador
    public static final Literal at_charger = Literal.parseLiteral("at(robot,charger)");
    public static final Literal next_to_charger = Literal.parseLiteral("next_to(robot,charger)");
    public static final Literal at_charger_aux = Literal.parseLiteral("at(auxiliar,charger)");
    public static final Literal next_to_charger_aux = Literal.parseLiteral("next_to(auxiliar,charger)");
    public static final Literal battery_level = Literal.parseLiteral("battery(B)");
    public static final Literal charger_occupied = Literal.parseLiteral("charger_occupied");
    public static final Literal charging = Literal.parseLiteral("charging");

    static Logger logger = Logger.getLogger(HouseEnv.class.getName());
    
    // Lista para gestionar los medicamentos del propietario
    private List<String> ownerMedicamentos = new ArrayList<>();
    
    // Objeto Calendar para gestionar el tiempo
    private Calendar calendar;

    HouseModel model; // the model of the grid

    @Override
    public void init(String[] args) {
        model = new HouseModel();
        try {
            calendar = new Calendar(this); // Inicialización del calendario
        } catch (Exception e) {
            System.out.println("Error al inicializar el calendario: " + e.getMessage());
            e.printStackTrace();
        }
        
        if (args.length == 1 && args[0].equals("gui")) {
            HouseView view = new HouseView(model);
            model.setView(view);
        }

        updatePercepts();
    }
	
    void updateAgentsPlace() {
        // get the robot location
        Location lRobot = model.getAgPos(0);
        // get the robot room location
        String RobotPlace = model.getRoom(lRobot);
        addPercept("robot", Literal.parseLiteral("atRoom("+RobotPlace+")"));
        addPercept("owner", Literal.parseLiteral("atRoom(robot,"+RobotPlace+")"));
        // get the owner location
        Location lOwner = model.getAgPos(1);
        // get the owner room location
        String OwnerPlace = model.getRoom(lOwner);
        addPercept("owner", Literal.parseLiteral("atRoom("+OwnerPlace+")"));  
        addPercept("robot", Literal.parseLiteral("atRoom(owner,"+OwnerPlace+")"));
        
        // Verificar si los agentes están en puertas
        if (lRobot.distance(model.lDoorHome)==0 ||
            lRobot.distance(model.lDoorKit1)==0 ||
            lRobot.distance(model.lDoorKit2)==0 ||
            lRobot.distance(model.lDoorSal1)==0 ||
            lRobot.distance(model.lDoorSal2)==0 ||
            lRobot.distance(model.lDoorBath1)==0 ||
            lRobot.distance(model.lDoorBath2)==0 ||
            lRobot.distance(model.lDoorBed1)==0 ||
            lRobot.distance(model.lDoorBed2)==0 ||
            lRobot.distance(model.lDoorBed3)==0) {
            addPercept("robot", Literal.parseLiteral("atDoor"));
        }
        
        if (lOwner.distance(model.lDoorHome)==0 ||
            lOwner.distance(model.lDoorKit1)==0 ||
            lOwner.distance(model.lDoorKit2)==0 ||
            lOwner.distance(model.lDoorSal1)==0 ||
            lOwner.distance(model.lDoorSal2)==0 ||
            lOwner.distance(model.lDoorBath1)==0 ||
            lOwner.distance(model.lDoorBath2)==0 ||
            lOwner.distance(model.lDoorBed1)==0 ||
            lOwner.distance(model.lDoorBed2)==0 ||
            lOwner.distance(model.lDoorBed3)==0) {
            addPercept("owner", Literal.parseLiteral("atDoor"));
        }
    }
      
    void updateThingsPlace() {
        // get the fridge location
        String fridgePlace = model.getRoom(model.lFridge);
        addPercept(Literal.parseLiteral("atRoom(fridge, "+fridgePlace+")"));
        String sofaPlace = model.getRoom(model.lSofa);
        addPercept(Literal.parseLiteral("atRoom(sofa, "+sofaPlace+")")); 
        String chair1Place = model.getRoom(model.lChair1);
        addPercept(Literal.parseLiteral("atRoom(chair1, "+chair1Place+")"));
        String chair2Place = model.getRoom(model.lChair2);
        addPercept(Literal.parseLiteral("atRoom(chair2, "+chair2Place+")"));
        String chair3Place = model.getRoom(model.lChair3);
        addPercept(Literal.parseLiteral("atRoom(chair3, "+chair3Place+")"));
        String chair4Place = model.getRoom(model.lChair4);
        addPercept(Literal.parseLiteral("atRoom(chair4, "+chair4Place+")"));
        String bateriasAuxPlace = model.getRoom(model.lBateriasAux);
        addPercept(Literal.parseLiteral("atRoom(bateriasAux, "+bateriasAuxPlace+")"));
        
        
        // Actualizar ubicaciones de camas
        String bed1Place = model.getRoom(model.lBed1);
        addPercept(Literal.parseLiteral("atRoom(bed1, "+bed1Place+")"));
        String bed2Place = model.getRoom(model.lBed2);
        addPercept(Literal.parseLiteral("atRoom(bed2, "+bed2Place+")"));
        String bed3Place = model.getRoom(model.lBed3);
        addPercept(Literal.parseLiteral("atRoom(bed3, "+bed3Place+")"));
        
        // Actualizar ubicación de lavadora
        String washerPlace = model.getRoom(model.lWasher);
        addPercept(Literal.parseLiteral("atRoom(washer, "+washerPlace+")"));
        
        // Ubicación del gabinete
        String cabinetPlace = model.getRoom(model.lMedCabinet);
        addPercept(Literal.parseLiteral("atRoom(cabinet, "+cabinetPlace+")"));
    }
	                                                       
    /** creates the agents percepts based on the HouseModel */
    void updatePercepts() {
        // clear the percepts of the agents
        clearPercepts("robot");
        clearPercepts("owner");
        clearPercepts("auxiliar");
        
        updateAgentsPlace();
        updateThingsPlace(); 
        
        Location lRobot = model.getAgPos(HouseModel.ROBOT_ID);
        Location lOwner = model.getAgPos(HouseModel.OWNER_ID);
        Location lAuxiliar = model.getAgPos(HouseModel.AUXILIAR_ID);
        
        // Añadir percepción del nivel de batería para robot y auxiliar
        int robotBatteryLevel = model.getBateriaRobot(0);
        int auxiliarBatteryLevel = model.getBateriaRobot(2);
        addPercept("robot", Literal.parseLiteral("battery(" + robotBatteryLevel + ")"));
        addPercept("auxiliar", Literal.parseLiteral("battery(" + auxiliarBatteryLevel + ")"));
        
        // Añadir percepciones del sistema de cargas parciales
        addPercept("robot", Literal.parseLiteral("cargas_parciales(" + 
            model.getCargasParciales(HouseModel.ROBOT_ID) + ")"));
        addPercept("robot", Literal.parseLiteral("energia_maxima(" + 
            model.getEnergiaMaxima(HouseModel.ROBOT_ID) + ")"));
            
        addPercept("auxiliar", Literal.parseLiteral("cargas_parciales(" + 
            model.getCargasParciales(HouseModel.AUXILIAR_ID) + ")"));
        addPercept("auxiliar", Literal.parseLiteral("energia_maxima(" + 
            model.getEnergiaMaxima(HouseModel.AUXILIAR_ID) + ")"));
        
        // Verificar si el auxiliar necesita batería de emergencia al inicio
        if (auxiliarBatteryLevel == 0) {
            addPercept("auxiliar", Literal.parseLiteral("bateria(0)"));
        }
        
        // Verificar si el robot está en el cargador
        if (lRobot.distance(model.lCargadorRobot) < 2) {
            addPercept("robot", at_charger);
            // Añadir percepción del estado de carga
            if (model.estaCargando(0)) {
                addPercept("robot", charging);
            }
        }
        if (lRobot.distance(model.lCargadorRobot) == 1) {
            addPercept("robot", next_to_charger);
        }
        
        // Verificar si el auxiliar está en el cargador
        if (lAuxiliar.distance(model.lCargadorRobot) < 2) {
            addPercept("auxiliar", at_charger_aux);
            // Añadir percepción del estado de carga
            if (model.estaCargando(2)) {
                addPercept("auxiliar", charging);
            }
        }
        if (lAuxiliar.distance(model.lCargadorRobot) == 1) {
            addPercept("auxiliar", next_to_charger_aux);
        }
        
        // Verificar si el cargador está ocupado por el robot
        if (model.estaCargando(0)) {
            addPercept("auxiliar", charger_occupied);
        }
        
        // Verificar distancias a diferentes ubicaciones para el robot
        if (lRobot.distance(model.lFridge)<2) {
            addPercept("robot", af);
        } 
        
        if (lOwner.distance(model.lFridge)<2) {
            addPercept("owner", oaf);
        } 
        
        // Percepciones para el auxiliar
        // Verificar si auxiliar está en/cerca del gabinete
        if (lAuxiliar.distance(model.lMedCabinet) < 2) {
            addPercept("auxiliar", Literal.parseLiteral("at(auxiliar,cabinet)"));
        }
        if (lAuxiliar.distance(model.lMedCabinet) == 1) {
            addPercept("auxiliar", Literal.parseLiteral("next_to(auxiliar,cabinet)"));
        }
        
        // Verificar si auxiliar está cerca del robot
        if (lAuxiliar.distance(lRobot) < 2) {
            addPercept("auxiliar", Literal.parseLiteral("at(auxiliar,robot)"));
        }
        if (lAuxiliar.distance(lRobot) == 1) {
            addPercept("auxiliar", Literal.parseLiteral("next_to(auxiliar,robot)"));
        }
        if (lOwner.distance(lAuxiliar) < 2) {
            addPercept("owner", Literal.parseLiteral("at(owner,auxiliar)"));
        }
        if (lOwner.distance(lAuxiliar) == 1) {
            addPercept("owner", Literal.parseLiteral("next_to(owner,auxiliar)"));
        }
        if (lOwner.distance(lRobot) < 2) {
            addPercept("owner", Literal.parseLiteral("at(owner,robot)"));
        }
        if (lOwner.distance(lRobot) == 1) {
            addPercept("owner", Literal.parseLiteral("next_to(owner,robot)"));
        }

        // Verificar si auxiliar está cerca del propietario
        if (lAuxiliar.distance(lOwner) < 2) {
            addPercept("auxiliar", Literal.parseLiteral("at(auxiliar,owner)"));
        }
        if (lAuxiliar.distance(lOwner) == 1) {
            addPercept("auxiliar", Literal.parseLiteral("next_to(auxiliar,owner)"));
        }
        if (lRobot.distance(lOwner) < 2) {
            addPercept("robot", Literal.parseLiteral("at(robot,owner)"));
        }
        if (lRobot.distance(lOwner) == 1) {
            addPercept("robot", Literal.parseLiteral("next_to(robot,owner)"));
        }
        
        // Verificar si auxiliar está en el punto de recogida
        if (lAuxiliar.distance(model.lPickup) < 2) {
            addPercept("auxiliar", Literal.parseLiteral("at(auxiliar,pickup)"));
            addPercept("auxiliar", ap);
        }
        if (lAuxiliar.distance(model.lPickup) == 1) {
            addPercept("auxiliar", next_to_p_auxiliar);
        }

        // Verificar si auxiliar está cerca de otros objetos
        if (lAuxiliar.distance(model.lFridge) < 2) {
            addPercept("auxiliar", Literal.parseLiteral("at(auxiliar,fridge)"));
        }
        if (lAuxiliar.distance(model.lFridge) == 1) {
            addPercept("auxiliar", Literal.parseLiteral("next_to(auxiliar,fridge)"));
        }

        if (lAuxiliar.distance(model.lWasher) < 2) {
            addPercept("auxiliar", Literal.parseLiteral("at(auxiliar,washer)"));
        }
        if (lAuxiliar.distance(model.lWasher) == 1) {
            addPercept("auxiliar", Literal.parseLiteral("next_to(auxiliar,washer)"));
        }

        // Verificar si auxiliar está cerca de puerta

        // Verificar si los agentes están cerca del punto de recogida
        if (lRobot.distance(model.lPickup) == 1) {
            addPercept("robot", next_to_p_robot);
        }
        
        if (lOwner.distance(model.lPickup) == 1) {
            addPercept("owner", next_to_p_owner);
        }
        
        if (lRobot.distance(model.lPickup) < 2) {
            addPercept("robot", ap);
        }
        
        if (lOwner.distance(model.lPickup) < 2) {
            addPercept("owner", oap);
        }
        
        // Verificar si los agentes están cerca del gabinete
        if (lRobot.distance(model.lMedCabinet) == 1) {
            addPercept("robot", next_to_c_robot);
        }
        
        if (lOwner.distance(model.lMedCabinet) == 1) {
            addPercept("owner", next_to_c_owner);
        }
        
        if (lRobot.distance(model.lMedCabinet) < 2) {
            addPercept("robot", ac);
        }
        
        if (lOwner.distance(model.lMedCabinet) < 2) {
            addPercept("owner", oac);
        }
        
        // Verificar distancia entre robot y owner
        if (lRobot.distance(lOwner)==1) {                                                     
            addPercept("robot", ao);
            addPercept("owner", next_to_owner_robot);
        }

        
        // Verificar posición en el gabinete
        if (lRobot.distance(model.lMedCabinet)==0) {
            addPercept("robot", ac);
            //System.out.println("[robot] está en el gabinete.");
        }
        
        // Verificar posición del owner en diferentes muebles
        if (lOwner.distance(model.lChair1)==0) {
            addPercept("owner", oac1);
            //System.out.println("[owner] is at Chair1.");
        }

        if (lOwner.distance(model.lChair2)==0) {
            addPercept("owner", oac2);
            //System.out.println("[owner] is at Chair2.");
        }

        if (lOwner.distance(model.lChair3)==0) {
            addPercept("owner", oac3);
            //System.out.println("[owner] is at Chair3.");
        }

        if (lOwner.distance(model.lChair4)==0) {                            
            addPercept("owner", oac4);
            //System.out.println("[owner] is at Chair4.");
        }
                                                                               
        if (lOwner.distance(model.lSofa)==0) {
            addPercept("owner", oasf);
            //System.out.println("[owner] is at Sofa.");
        }
        
        // Verificar posición del owner en camas
        if (lOwner.distance(model.lBed1) == 0) {
            addPercept("owner", oab1);
            //System.out.println("[owner] is at Bed1.");
        }
        
        if (lOwner.distance(model.lBed2) == 0) {
            addPercept("owner", oab2);
            //System.out.println("[owner] is at Bed2.");
        }
        
        if (lOwner.distance(model.lBed3) == 0) {
            addPercept("owner", oab3);
            //System.out.println("[owner] is at Bed3.");
        }
        
        // Verificar posición en lavadora
        if (lRobot.distance(model.lWasher) < 2) {
            addPercept("robot", aw);
            //System.out.println("[robot] is at Washer.");
        }
        
        if (lOwner.distance(model.lWasher) < 2) {
            addPercept("owner", oaw);
          //  System.out.println("[owner] is at Washer.");
        }

        if (lOwner.distance(model.lBateriasAux) < 2) {
            addPercept("owner", oab);
        }


        // Añadir información sobre día y noche basada en la hora
        int hour = calendar.getHora();
        addPercept("robot", Literal.parseLiteral("hour(" + hour + ")"));
        addPercept("owner", Literal.parseLiteral("hour(" + hour + ")"));
        
        if (hour < 8 || hour >= 22) {
            addPercept("robot", Literal.parseLiteral("noche"));
            addPercept("owner", Literal.parseLiteral("noche"));
        } else {
            addPercept("robot", Literal.parseLiteral("dia"));
            addPercept("owner", Literal.parseLiteral("dia"));
        }
        
    
        // Añadir medicamentos que tiene el propietario
        for (String medicamento : model.getOwnerMedicamentos()) {
            Literal hasMedicamento = Literal.parseLiteral("has(owner," + medicamento + ")");
            addPercept("robot", hasMedicamento);
            addPercept("owner", hasMedicamento);
        }
        
        // Verificar posición en puertas
        if (lRobot.distance(model.lDoorBath1) == 0) {
            addPercept("robot", adbat1);
        }
        if (lRobot.distance(model.lDoorBath2) == 0) {
            addPercept("robot", adbat2);
        }
        if (lRobot.distance(model.lDoorBed1) == 0) {
            addPercept("robot", adb1);
        }
        if (lRobot.distance(model.lDoorBed2) == 0) {
            addPercept("robot", adb2);
        }
        if (lRobot.distance(model.lDoorBed3) == 0) {
            addPercept("robot", adb3);
        }
        if (lRobot.distance(model.lDoorKit1) == 0) {
            addPercept("robot", adk1);
        }
        if (lRobot.distance(model.lDoorKit2) == 0) {
            addPercept("robot", adk2);
        }
        if (lRobot.distance(model.lDoorSal1) == 0) {
            addPercept("robot", ads1);
        }
        if (lRobot.distance(model.lDoorSal2) == 0) {
            addPercept("robot", ads2);
        }
        if (lRobot.distance(model.lDoorHome) == 0) {
            addPercept("robot", adh);
        }
    }


    @Override
    public boolean executeAction(String agName, Structure action) {
        boolean result = false;
        
        try {
            if (agName.equals("robot")) {
                result = executerobotAction(action);
            } else if (agName.equals("owner")) {
                result = executeOwnerAction(action);
            } else if (agName.equals("auxiliar")) {
                result = executeAuxiliarAction(action);
            }
            
            // Verificar y reponer medicamentos después de cada acción
            verificarYReponerMedicamentos();
            
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        if (result) {
            updatePercepts();
            try {
                Thread.sleep(200);
            } catch (Exception e) {}
        }
        return result;
    }
    
    private boolean executerobotAction(Structure action) {
        boolean result = false;
        
        if(action.getFunctor().equals("move_towards")){
        }else{
            System.out.println("["+ "robot" +"] doing: "+action); 
        }
        
        if (action.equals(of)) { // of = open(fridge)
            result = model.openFridge();
        } else if (action.equals(clf)) { // clf = close(fridge)
            result = model.closeFridge();
        } else if (action.equals(oc)) { // oc = open(cabinet)
            result = model.openCabinet();
        } else if (action.equals(clc)) { // clc = close(cabinet)
            result = model.closeCabinet();
        } else if (action.getFunctor().equals("move_towards")) {
            String l = action.getTerm(0).toString();
            Location dest = getLocationFromTerm(l);
            if (dest != null) {
                result = model.moveTowards(HouseModel.ROBOT_ID, dest);
            }
        } else if (action.getFunctor().equals("apartar")) {
            result = model.apartar(HouseModel.ROBOT_ID);
            if (result) {
                model.reducirBateria(HouseModel.ROBOT_ID, 1); // Reducir batería al apartarse
            }
        } else if (action.getFunctor().equals("takeMedication")) {
            String medicamento = action.getTerm(1).toString();
            result = model.takeMedication(HouseModel.ROBOT_ID,medicamento);
        } else if (action.getFunctor().equals("handInMedicamento")) {
            String medicamento = action.getTerm(0).toString();
            result = model.handInMedicamento(HouseModel.ROBOT_ID);
            model.addOwnerMedicamento(medicamento);
        } else if (action.getFunctor().equals("comprobarConsumo")) {
            String medicamento = action.getTerm(0).toString();
            int num = Integer.parseInt(action.getTerm(1).toString());
            result = model.comprobarConsumo(medicamento, num);
        } else if (action.getFunctor().equals("comprobarBateria")) {
            Location dest = model.getLocation(action.getTerm(0).toString());
            result = model.comprobarBateria(HouseModel.ROBOT_ID, dest);
        } else if (action.getFunctor().equals("cargarBateria")) {
            result = model.cargarBateria(HouseModel.ROBOT_ID);
        } else if (action.getFunctor().equals("cargarBateriaParcial")) {
            Term[] args = action.getTermsArray();
            if (args.length == 1) {
                try {
                    int energiaDeseada = (int)((NumberTerm)args[0]).solve();
                    result = model.cargarBateriaParcial(HouseModel.ROBOT_ID, energiaDeseada, 
                                                       calendar.getHora());
                } catch (Exception e) {
                    logger.warning("Error al procesar cargarBateriaParcial para robot: " + e.getMessage());
                    result = false;
                }
            } else {
                result = false;
            }
        } else if (action.getFunctor().equals("reducirBateria")) {
            int num = Integer.parseInt(action.getTerm(0).toString());
            result = model.reducirBateria(HouseModel.ROBOT_ID, num);
        } else if (action.getFunctor().equals("puedeCargarBateria")) {
            result = model.puedeCargarBateria(HouseModel.ROBOT_ID);
        }else if (action.getFunctor().equals("comprobarBateriaAuxiliar")) {
            result = model.comprobarBateriaAuxiliar();
        } else if (action.getFunctor().equals("verificarUltimaMedicinaConsumida")) {
            result = model.verificarUltimaMedicinaConsumida();
        } else if (action.getFunctor().equals("bateriaAuxRecibida")) {
            result = model.addBateriaAux(0);
            if (result) {
                System.out.println("[robot] Batería auxiliar recibida - batería actual: " + model.getBateriaRobot(0));
            }
        }
        
        return result;
    }
    
    private boolean executeOwnerAction(Structure action) {
        boolean result = false;
        
        if(action.getFunctor().equals("move_towards")){
           
        }else{
            System.out.println("["+ "owner" +"] doing: "+action);
        }
        
        if (action.getFunctor().equals("sit")) {
            String l = action.getTerm(0).toString();
            Location dest = null;
            switch (l) {
                case "chair1": dest = model.lChair1; break;
                case "chair2": dest = model.lChair2; break;
                case "chair3": dest = model.lChair3; break;
                case "chair4": dest = model.lChair4; break;
                case "sofa": dest = model.lSofa; break;
                case "bed1": dest = model.lBed1; break;
                case "bed2": dest = model.lBed2; break;
                case "bed3": dest = model.lBed3; break;
            }
            if (dest != null) {
                result = model.sit(1, dest);
            }
        } else if (action.equals(of)) {
            result = model.openFridge();
        } else if (action.equals(clf)) {
            result = model.closeFridge();
        } else if (action.equals(oc)) {
            result = model.openCabinet();
        } else if (action.equals(clc)) {
            result = model.closeCabinet();
        } else if (action.getFunctor().equals("takeMedication")) {
            String medicamento = action.getTerm(1).toString();
            // Verificar si el medicamento está caducado
            if (model.isMedicationExpired(medicamento, 1)) {
                // El owner ha detectado un medicamento caducado
                // Añadir percepción para que el owner notifique al auxiliar
                addPercept("owner", Literal.parseLiteral("medicinaCaducada(" + medicamento + ")"));
                model.reponerMedicamentoCaducado(medicamento); // Reponer automáticamente en segundo plano
                result = false; // No permitir tomar el medicamento caducado
            } else {
                result = model.takeMedication(1, medicamento);
            }
        } else if (action.getFunctor().equals("handInMedicamento")) {
            String medicamento = action.getTerm(0).toString();
            result = model.handInMedicamento(1);
            if (result) {
                model.addOwnerMedicamento(medicamento);
                // Añadir percepción de que el owner tiene el medicamento
                addPercept("owner", Literal.parseLiteral("has(owner," + medicamento + ")"));
                addPercept("robot", Literal.parseLiteral("has(owner," + medicamento + ")"));
            }
        } else if (action.getFunctor().equals("move_towards")) {
            String l = action.getTerm(0).toString();
            Location dest = getLocationFromTerm(l);
            if (dest != null) {
                result = model.moveTowards(HouseModel.OWNER_ID, dest);
            }
        } else if (action.getFunctor().equals("consume")) {
            String medicamento = action.getTerm(0).toString();
            model.removeOwnerMedicamento(medicamento);
            // Eliminar percepción de que el owner tiene el medicamento
            removePercept("owner", Literal.parseLiteral("has(owner," + medicamento + ")"));
            removePercept("robot", Literal.parseLiteral("has(owner," + medicamento + ")"));
            result = true;
        } else if (action.getFunctor().equals("giveBateriaAux")) {
            result = model.tomarBateriaAux();
            if (result) {
                System.out.println("[owner] Tomando batería auxiliar - disponibles: " + model.getBateriasAuxDisponibles());
            }
        }
        
        return result;
    }
    
    private boolean executeAuxiliarAction(Structure action) {
        boolean result = false;
        if(action.getFunctor().equals("move_towards")){
        }else{
            System.out.println("["+ "auxiliar" +"] doing: "+action); 
        }
        
        if (action.equals(of)) { // of = open(fridge)
            result = model.openFridge();
        } else if (action.equals(clf)) { // clf = close(fridge)
            result = model.closeFridge();
        } else if (action.equals(oc)) { // oc = open(cabinet)
            result = model.openCabinet();
        } else if (action.equals(clc)) { // clc = close(cabinet)
            result = model.closeCabinet();
        } else if (action.getFunctor().equals("move_towards")) {
            String l = action.getTerm(0).toString();
            Location dest = getLocationFromTerm(l);
            if (dest != null) {
                result = model.moveTowards(HouseModel.AUXILIAR_ID, dest);
            }
        } else if (action.getFunctor().equals("apartar")) {
            result = model.apartar(HouseModel.AUXILIAR_ID);
            if (result) {
                model.reducirBateria(HouseModel.AUXILIAR_ID, 1); // Reducir batería al apartarse
            }
        } else if (action.getFunctor().equals("handInMedicamento")) {
            result = model.handInMedicamento(HouseModel.AUXILIAR_ID);
        } else if (action.getFunctor().equals("comprobarBateria")) {
            Location dest = model.getLocation(action.getTerm(0).toString());
            result = model.comprobarBateria(HouseModel.AUXILIAR_ID, dest);
        } else if (action.getFunctor().equals("cargarBateria")) {
            result = model.cargarBateria(HouseModel.AUXILIAR_ID);
        } else if (action.getFunctor().equals("cargarBateriaParcial")) {
            Term[] args = action.getTermsArray();
            if (args.length == 1) {
                try {
                    int energiaDeseada = (int)((NumberTerm)args[0]).solve();
                    result = model.cargarBateriaParcial(HouseModel.AUXILIAR_ID, energiaDeseada, 
                                                       calendar.getHora());
                } catch (Exception e) {
                    logger.warning("Error al procesar cargarBateriaParcial para auxiliar: " + e.getMessage());
                    result = false;
                }
            } else {
                result = false;
            }
        } else if (action.getFunctor().equals("reducirBateria")) {
            int num = Integer.parseInt(action.getTerm(0).toString());
            result = model.reducirBateria(HouseModel.AUXILIAR_ID, num);
        } else if (action.getFunctor().equals("recogerMedicina")) {
            String medicamento = action.getTerm(0).toString();
            addPercept("auxiliar", Literal.parseLiteral("recogerMedicina(" + medicamento + ")"));
            result = true;
        } else if (action.getFunctor().equals("puedeCargarBateria")) {
            result = model.puedeCargarBateria(2);
        } else if (action.getFunctor().equals("takeMedication")) {
            String medicamento = action.getTerm(1).toString();
            // Verificar si el medicamento está caducado
            if (model.isMedicationExpired(medicamento, 2)) {
                // El auxiliar ha detectado un medicamento caducado
                // Añadir percepción para que el auxiliar notifique al robot
                addPercept("auxiliar", Literal.parseLiteral("medicinaCaducada(" + medicamento + ")"));
                model.reponerMedicamentoCaducado(medicamento); // Reponer automáticamente en segundo plano
                result = false; // No permitir tomar el medicamento caducado
            } else {
                result = model.takeMedication(1, medicamento);
            }
        } else if (action.getFunctor().equals("darMedicamento")) {
            result = model.darMedicamento();
        } else if (action.getFunctor().equals("comprobarBateriaRepuesto")) {
            result = model.comprobarBateriaRepuesto();
        } else if (action.getFunctor().equals("bateriaAuxRecibida")) {
            result = model.addBateriaAux(2);
            if (result) {
                System.out.println("[auxiliar] Batería auxiliar recibida - batería actual: " + model.getBateriaRobot(2));
            }
        }
        
        return result;
    }
    
    // Método para verificar y reponer automáticamente medicamentos
    private void verificarYReponerMedicamentos() {
        // Lista de medicamentos a verificar
        String[] medicationNames = {"paracetamol", "ibuprofeno", "lorazepam", "aspirina", "fent"};
        
        for (String medName : medicationNames) {
            Medication med = model.getMedication(medName);
            if (med != null && med.getQuantity() < 1) {
                model.addMedication(medName, 20);
                model.resetExpiredStatus(medName);
                System.out.println("Medicamento " + medName + " repuesto automáticamente a 20 unidades");
            } else if (med == null) {
                // Create new medication if doesn't exist
                model.addMedication(medName, 20);
                model.resetExpiredStatus(medName);
                System.out.println("Medicamento " + medName + " creado y repuesto automáticamente a 20 unidades");
            }
        }
    }
    
    // Método para obtener ubicación a partir de un término
    private Location getLocationFromTerm(String term) {
        Location dest = null;
        switch (term) {
            case "fridge": dest = model.lFridge; break;
            case "owner": dest = model.getAgPos(HouseModel.OWNER_ID); break;
            case "robot": dest = model.getAgPos(HouseModel.ROBOT_ID); break;
            case "auxiliar": dest = model.getAgPos(HouseModel.AUXILIAR_ID); break;
            case "chair1": dest = model.lChair1; break;
            case "chair2": dest = model.lChair2; break;
            case "chair3": dest = model.lChair3; break;
            case "chair4": dest = model.lChair4; break;
            case "sofa": dest = model.lSofa; break;
            case "washer": dest = model.lWasher; break;
            case "cabinet": dest = model.lMedCabinet; break;
            case "pickup": dest = model.lPickup; break;
            case "bed1": dest = model.lBed1; break;
            case "bed2": dest = model.lBed2; break;
            case "bed3": dest = model.lBed3; break;
            case "doorBath1": dest = model.lDoorBath1; break;
            case "doorBath2": dest = model.lDoorBath2; break;
            case "doorBed1": dest = model.lDoorBed1; break;
            case "doorBed2": dest = model.lDoorBed2; break;
            case "doorBed3": dest = model.lDoorBed3; break;
            case "doorKit1": dest = model.lDoorKit1; break;
            case "doorKit2": dest = model.lDoorKit2; break;
            case "doorSal1": dest = model.lDoorSal1; break;
            case "doorSal2": dest = model.lDoorSal2; break;
            case "doorHome": dest = model.lDoorHome; break;
            case "charger": dest = model.lCargadorRobot; break;
            case "bateriasAux": dest = model.lBateriasAux; break;
        }
        return dest;
    }
    
    // Métodos para gestionar los medicamentos del owner
    public List<String> getOwnerMedicamentos() {
        return model.getOwnerMedicamentos();
    }
    
    public void addMedicamento(String medicamento, int quantity) {
        model.addMedication(medicamento, quantity);
    }
    
    // Método para obtener la hora actual del calendario
    public int getCurrentHour() {
        return calendar.getHora();
    }

    // Implementación de CalendarListener
    @Override
    public void updateTime(int hour) {
        // OPCIÓN C: Actualizar carga de batería basada en tiempo simulado
        model.actualizarCarga(hour);
        updatePercepts();
    }
}