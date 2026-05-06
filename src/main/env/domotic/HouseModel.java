package domotic;

import jason.environment.grid.GridWorldModel;
import jason.environment.grid.Location;
import jason.environment.grid.Area;
import jason.asSyntax.*;

import java.util.HashMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import java.util.Set;
import java.util.Date;
import java.util.Calendar;

/** class that implements the Model of Domestic Robot application */
public class HouseModel extends GridWorldModel {

    // constants for the grid objects

    public static final int COLUMN = 2;
    public static final int CHAIR = 4;
    public static final int SOFA = 8;
    public static final int FRIDGE = 16;
    public static final int WASHER = 32;
    public static final int DOOR = 64;
    public static final int CHARGER = 128;
    public static final int TABLE = 256;
    public static final int BED = 512;
    public static final int WALLV = 1024;
    public static final int MEDCABINET = 2048;
    public static final int puntoRecogida = 4096;
    public static final int BATERIAS_AUX = 8192;
    // Gabinete de medicamentos

    // Constantes para Agent IDs
    public static final int ROBOT_ID = 0;
    public static final int OWNER_ID = 1;
    public static final int AUXILIAR_ID = 2;

    // Constantes para la batería
    public static final int MAX_BATTERY_ROBOT = 450; // 24x12 celdas
    public static final int MAX_BATTERY_AUX = 500; // 24x12 celdas
    public static final int BATERIA_AUX_CAPACITY = 100; // Capacidad de batería auxiliar

   

    // the grid size
    public static final int GSize = 12; // Cells
    public final int GridSize = 1080; // Width

    private boolean fridgeOpen = false; // whether the fridge is open
    private boolean cabinetOpen = false; 
    private int carryingMedicamentos = 0; 
    private boolean estaCargandoR = false;
    private boolean estaCargandoA = false;
    private int agenteCargando = -1; // -1: nadie, 0: robot, 2: auxiliar
    private ArrayList<String> ownerMedicamentos = new ArrayList<>();
    private int bateriasAuxDisponibles = 50; // Número de baterías auxiliares disponibles

    // Unified medication structure - replaces old separate maps
    private Map<String, Medication> medications = new HashMap<>();
    
    // Flag para detectar consumo de última medicina
    private boolean ultimaMedicinaConsumida = false;

    private int ownerMove = 0;

    private int bateriaRobot = 288; // Inicialización con batería máxima
    private int bateriaAux = 288; // Inicialización con batería 0 para probar caso de uso
    
    // Sistema de carga no-bloqueante basado en tiempo simulado (OPCIÓN C SIMPLIFICADA)
    private Map<Integer, Integer> horaInicioCarga = new HashMap<>(); // agente -> hora de inicio
    private Map<Integer, Integer> bateriaInicial = new HashMap<>();  // agente -> batería al iniciar carga
    
    // Sistema de cargas parciales
    private Map<Integer, Integer> cargasParcialesPorAgente = new HashMap<>(); // agente -> contador
    private Map<Integer, Integer> energiaMaximaPorAgente = new HashMap<>();  // agente -> energía máxima actual
    private Map<Integer, Integer> energiaObjetivoPorAgente = new HashMap<>(); // agente -> energía objetivo de carga actual

    // Initialization of the objects Location on the domotic home scene
    public Location lSofa = new Location(GSize / 2, GSize - 2);
    public Location lChair1 = new Location(GSize / 2 + 2, GSize - 3);
    public Location lChair3 = new Location(GSize / 2 - 1, GSize - 3);
    public Location lChair2 = new Location(GSize / 2 + 1, GSize - 4);
    public Location lChair4 = new Location(GSize / 2, GSize - 4);
    public Location lWasher = new Location(9, 0);
    public Location lFridge = new Location(2, 0);
    public Location lTable = new Location(GSize / 2, GSize - 3);
    public Location lVacio = new Location(GSize / 2 + 1, GSize - 3);
    public Location lBed2 = new Location(GSize + 2, 0);
    public Location lBed3 = new Location(GSize * 2 - 3, 0);
    public Location lBed1 = new Location(GSize + 1, GSize * 3 / 4);
    public Location lMedCabinet = new Location(0, 3); // Movido a una posición más accesible en la cocina
    public Location lPickup = new Location(GSize - 1, GSize - 1); // Punto de recogida en la entrada
    public Location lCargadorRobot = new Location(23, 5); // Posición del cargador
    public Location lBateriasAux = new Location(6, 3); // Punto de baterías auxiliares cerca del gabinete
    
    // Initialization of the doors location on the domotic home scene
    public Location lDoorHome = new Location(0, GSize - 1);
    public Location lDoorKit1 = new Location(0, GSize / 2);
    public Location lDoorKit2 = new Location(GSize / 2 + 1, GSize / 2 - 1);
    public Location lDoorSal1 = new Location(GSize / 4, GSize - 1);
    public Location lDoorSal2 = new Location(GSize + 1, GSize / 2);
    public Location lDoorBed1 = new Location(GSize - 1, GSize / 2);
    public Location lDoorBath1 = new Location(GSize - 1, GSize / 4 + 1);
    public Location lDoorBed3 = new Location(GSize * 2 - 1, GSize / 4 + 1);
    public Location lDoorBed2 = new Location(GSize + 1, GSize / 4 + 1);
    public Location lDoorBath2 = new Location(GSize * 2 - 4, GSize / 2 + 1);

    // Initialization of the area modeling the home rooms
    public static final Area kitchen = new Area(0, 0, GSize / 2 + 1, GSize / 2 - 1);
    public static final Area livingroom = new Area(GSize / 3, GSize / 2 + 1, GSize, GSize - 1);
    public static final Area bath1 = new Area(GSize / 2 + 2, 0, GSize - 1, GSize / 3);
    public static final Area bath2 = new Area(GSize * 2 - 3, GSize / 2 + 1, GSize * 2 - 1, GSize - 1);
    public static final Area bedroom1 = new Area(GSize + 1, GSize / 2 + 1, GSize * 2 - 4, GSize - 1);
    public static final Area bedroom2 = new Area(GSize, 0, GSize * 3 / 4 - 1, GSize / 3);
    public static final Area bedroom3 = new Area(GSize * 3 / 4, 0, GSize * 2 - 1, GSize / 3);
    public static final Area hall = new Area(0, GSize / 2 + 1, GSize / 4, GSize - 1);
    public static final Area hallway = new Area(GSize / 2 + 2, GSize / 2 - 1, GSize * 2 - 1, GSize / 2);
    /*
     * Modificar el modelo para que la casa sea un conjunto de habitaciones
     * Dar un codigo a cada habitación y vincular un Area a cada habitación
     * Identificar los objetos de manera local a la habitación en que estén
     * Crear un método para la identificación del tipo de agente existente
     * Identificar objetos globales que precisen de un único identificador
     */

    public HouseModel() {
        // create a GSize x 2GSize grid with 3 mobile agents (robot, owner, and auxiliary)
        super(2 * GSize, GSize, 3);

        // Initialize medications using unified structure
        String[] medicationNames = {"paracetamol", "ibuprofeno", "lorazepam", "aspirina", "fent"};
        for (String medName : medicationNames) {
            Medication medication = new Medication(medName, 20);
            medications.put(medName, medication);
        }
        
        // Inicializar sistema de cargas parciales
        energiaMaximaPorAgente.put(ROBOT_ID, MAX_BATTERY_ROBOT);
        energiaMaximaPorAgente.put(AUXILIAR_ID, MAX_BATTERY_AUX);
        
        cargasParcialesPorAgente.put(ROBOT_ID, 0);
        cargasParcialesPorAgente.put(AUXILIAR_ID, 0);
        
        energiaObjetivoPorAgente.put(ROBOT_ID, MAX_BATTERY_ROBOT);
        energiaObjetivoPorAgente.put(AUXILIAR_ID, MAX_BATTERY_AUX);

        // initial location of agents
        setAgPos(0, 5, 7); // robot
        setAgPos(1, 5, 9); // owner
        setAgPos(2, 2, 2); // auxiliary at pickup point

        // Do a new method to create literals for each object placed on
        // the model indicating their nature to inform agents their existence

        // initial location of fridge and owner
        add(FRIDGE, lFridge);
        add(WASHER, lWasher);
        add(SOFA, lSofa);
        add(CHAIR, lChair2);
        add(CHAIR, lChair3);
        add(CHAIR, lChair4);
        add(CHAIR, lChair1);
        add(TABLE, lTable);
        add(BED, lBed1);
        add(BED, lBed2);
        add(BED, lBed3);
        add(MEDCABINET, lMedCabinet); // Añadir gabinete de medicamentos
        add(CHARGER, lCargadorRobot); // Añadir cargador
        add(puntoRecogida, lPickup); // Añadir punto de recogida
        add(BATERIAS_AUX, lBateriasAux); // Añadir punto de baterías auxiliares

        addWall(GSize / 2 + 1, 0, GSize / 2 + 1, GSize / 2 - 2);
        add(DOOR, lDoorKit2);
        // addWall(GSize/2+1, GSize/2-1, GSize/2+1, GSize-2);
        add(DOOR, lDoorSal1);

        addWall(GSize / 2 + 1, GSize / 4 + 1, GSize - 2, GSize / 4 + 1);
        // addWall(GSize+1, GSize/4+1, GSize*2-1, GSize/4+1);
        add(DOOR, lDoorBath1);
        // addWall(GSize+1, GSize*2/5+1, GSize*2-2, GSize*2/5+1);
        addWall(GSize + 2, GSize / 4 + 1, GSize * 2 - 2, GSize / 4 + 1);
        addWall(GSize * 2 - 6, 0, GSize * 2 - 6, GSize / 4);
        add(DOOR, lDoorBed1);

        addWall(GSize, 0, GSize, GSize / 4 + 1);
        // addWall(GSize+1, GSize/4+1, GSize, GSize/4+1);
        add(DOOR, lDoorBed2);

        addWall(1, GSize / 2, GSize / 2 + 1, GSize / 2);
        add(DOOR, lDoorKit1);
        add(DOOR, lDoorSal2);

        addWall(GSize / 4, GSize / 2 + 1, GSize / 4, GSize - 2);

        addWall(GSize, GSize / 2, GSize, GSize - 1);
        addWall(GSize * 2 - 4, GSize / 2 + 2, GSize * 2 - 4, GSize - 1);
        addWall(GSize / 2 + 3, GSize / 2, GSize, GSize / 2);
        addWall(GSize + 2, GSize / 2, GSize * 2 - 1, GSize / 2);
        add(DOOR, lDoorBed3);
        add(DOOR, lDoorBath2);
    }

    public String getRoom(Location thing) {
        String byDefault = "kitchen";

        if (bath1.contains(thing)) {
            byDefault = "bath1";
        }
        if (bath2.contains(thing)) {
            byDefault = "bath2";
        }
        if (bedroom1.contains(thing)) {
            byDefault = "bedroom1";
        }
        if (bedroom2.contains(thing)) {
            byDefault = "bedroom2";
        }
        if (bedroom3.contains(thing)) {
            byDefault = "bedroom3";
        }
        if (hallway.contains(thing)) {
            byDefault = "hallway";
        }
        if (hall.contains(thing)) {
            byDefault = "hall";
        }
        return byDefault;
    }

    public Location getRoomCenter(String thing) {
        Location toret = kitchen.center();

        if (thing.equals("bath1")) {
            toret = bath1.center();
        }
        if (thing.equals("bath2")) {
            toret = bath2.center();
        }
        if (thing.equals("bedroom1")) {
            toret = bedroom1.center();
        }
        if (thing.equals("bedroom2")) {
            toret = bedroom2.center();
        }
        if (thing.equals("bedroom3")) {
            toret = bedroom3.center();
        }
        if (thing.equals("hallway")) {
            toret = hallway.center();
        }
        if (thing.equals("hall")) {
            toret = hall.center();
        }
        return toret;
    }

    boolean sit(int Ag, Location dest) {
        Location loc = getAgPos(Ag);
        if (loc.isNeigbour(dest)) {
            setAgPos(Ag, dest);
        }
        return true;
    }

    boolean openFridge() {
        if (!fridgeOpen) {
            fridgeOpen = true;
            return true;
        } else {
            return false;
        }
    }

    boolean closeFridge() {
        if (fridgeOpen) {
            fridgeOpen = false;
            return true;
        } else {
            return false;
        }
    }

    boolean openCabinet() {
        cabinetOpen = true;
        return true;
    }

    boolean closeCabinet() {
        cabinetOpen = false;
        return true;
    }

    boolean canMoveTo(int Ag, int x, int y) {
        // NUEVO: Verificar energía antes de movimiento (solo agentes robóticos)
        if (Ag != OWNER_ID) { // Robot (0) y Auxiliar (2) necesitan energía
            int currentBattery = getBateriaRobot(Ag);
            if (currentBattery <= 0) {
                // No puede moverse sin energía
                return false;
            }
        }
        
        // Verificar que la posición está dentro de los límites del grid
        if (!(x < 0 || x >= 24 || y < 0 || y >= 12)) {
            if (!(x == 7 && y == 9)) {
                // Verificar explícitamente si la posición está en una cama o cerca de ella
                // Las camas ocupan 2x2 celdas según el código de dibujo
                if ((x >= lBed1.x && x <= lBed1.x + 1 && y >= lBed1.y && y <= lBed1.y + 1) ||
                        (x >= lBed2.x && x <= lBed2.x + 1 && y >= lBed2.y && y <= lBed2.y + 1) ||
                        (x >= lBed3.x && x <= lBed3.x + 1 && y >= lBed3.y && y <= lBed3.y + 1)) {
                    return false;
                }

                // Continuar con la lógica original
                if (Ag == ROBOT_ID) { // Robot
                    return (isFree(x, y) && !hasObject(WASHER, x, y) && !hasObject(TABLE, x, y) &&
                            !hasObject(SOFA, x, y) && !hasObject(CHAIR, x, y) && !hasObject(FRIDGE, x, y)
                            && !hasObject(BED, x, y)
                            && !hasObject(MEDCABINET, x, y)
                            && !hasObject(puntoRecogida, x, y)
                            && !hasObject(BATERIAS_AUX, x, y)); // Robot no puede ir al punto de recogida
                } else if (Ag == OWNER_ID) { // Owner
                    return (isFree(x, y) && !hasObject(WASHER, x, y) && !hasObject(TABLE, x, y)
                            && !hasObject(FRIDGE, x, y)
                            && !hasObject(MEDCABINET, x, y)
                            && !hasObject(puntoRecogida, x, y)
                            && !hasObject(BATERIAS_AUX, x, y)); // Owner no puede ir al punto de recogida, puede ir a baterías auxiliares
                } else { // Auxiliary agent
                    return (isFree(x, y) && !hasObject(WASHER, x, y) && !hasObject(TABLE, x, y) &&
                            !hasObject(SOFA, x, y) && !hasObject(CHAIR, x, y) && !hasObject(FRIDGE, x, y)
                            && !hasObject(BED, x, y)
                            && !hasObject(MEDCABINET, x, y)
                            && !hasObject(BATERIAS_AUX, x, y));
                   
                }
            }
        }
        return false;
    }

    public int getOwnerMove() {
        return ownerMove;
    }

    public void calculateOwnerDir(int Ag, Location dest) {
        if (Ag == OWNER_ID) {
            Location ag = getAgPos(Ag);
            if (ag.x + 1 == dest.x) {
                ownerMove = 1;
            } else if (ag.x - 1 == dest.x) {
                ownerMove = 3;
            } else if (ag.y + 1 == dest.y) {
                ownerMove = 2;
            } else {
                ownerMove = 0;
            }
        }
    }

    public boolean moveTowards(int Ag, Location dest) {

        AStar path = new AStar(this, Ag, getAgPos(Ag), dest);
        Location nextMove = path.getNextMove();
        if (nextMove != null) {
            calculateOwnerDir(Ag, nextMove);
            setAgPos(Ag, nextMove);
            // Consumir energía por movimiento (solo agentes robóticos)
            if (Ag != OWNER_ID) {
                reducirBateria(Ag, 1);
            }
            return true;
        } else {
            for (int i = 0; i < agPos.length; i++) {
                if (i != Ag) {
                    path.setNonSolidNode(getAgPos(i));
                }
            }
            nextMove = path.getNextMove();
            if (nextMove != null && isFree(nextMove)) {
                calculateOwnerDir(Ag, nextMove);
                setAgPos(Ag, nextMove);
                // Consumir energía por movimiento (solo agentes robóticos)
                if (Ag != OWNER_ID) {
                    reducirBateria(Ag, 1);
                }
                return true;
            }
        }
        return false;
    }

    // Método auxiliar para intentar un movimiento simple hacia el destino
    private boolean trySimpleMove(int Ag, Location dest) {
        Location agPos = getAgPos(Ag);
        int dx = Integer.compare(dest.x, agPos.x); // -1, 0, o 1
        int dy = Integer.compare(dest.y, agPos.y); // -1, 0, o 1

        // Intentar moverse preferentemente en la dirección del destino
        Location[] options = new Location[4];
        options[0] = new Location(agPos.x + dx, agPos.y);
        options[1] = new Location(agPos.x, agPos.y + dy);
        options[2] = new Location(agPos.x + dx, agPos.y + dy);
        options[3] = new Location(agPos.x - dx, agPos.y - dy);

        for (Location option : options) {
            if (canMoveTo(Ag, option.x, option.y)) {
                calculateOwnerDir(Ag, option);
                setAgPos(Ag, option);
                return true;
            }
        }

        return false;
    }

    public boolean apartar(int Ag) {
        Location loc = getAgPos(Ag);
        ArrayList<Location> dirs = new ArrayList<>();
        boolean aux;
        aux = canMoveTo(Ag, loc.x, loc.y - 1) ? dirs.add(new Location(loc.x, loc.y - 1)) : false;
        aux = canMoveTo(Ag, loc.x, loc.y + 1) ? dirs.add(new Location(loc.x, loc.y + 1)) : false;
        aux = canMoveTo(Ag, loc.x - 1, loc.y) ? dirs.add(new Location(loc.x - 1, loc.y)) : false;
        aux = canMoveTo(Ag, loc.x + 1, loc.y) ? dirs.add(new Location(loc.x + 1, loc.y)) : false;

        if (dirs.size() > 0) {
            int random = (int) (Math.random() * dirs.size());
            setAgPos(Ag, dirs.get(random));
        }
        return dirs.size() > 0;
    }

    int getAvailableMedication(String medicamento) {
        Medication med = medications.get(medicamento);
        if (med != null) {
            return med.getQuantity();
        }
        return 0; // Return 0 if medication not found
    }

    public void reduceAvailableMedication(String medicamento) {
        Medication med = medications.get(medicamento);
        if (med != null && med.canReduce(1)) {
            med.reduce(1);
            if (med.getQuantity() == 0) {
                ultimaMedicinaConsumida = true; // Flag: se consumió la última medicina
                med.replenish(20); // Reposición automática
            }
        }
    }
    
    // Método para verificar y limpiar el flag de última medicina consumida
    public boolean verificarUltimaMedicinaConsumida() {
        if (ultimaMedicinaConsumida) {
            ultimaMedicinaConsumida = false; // Reset flag
            return true; // Owner SÍ consumió la última medicina
        }
        return false; // Owner NO consumió medicina o no era la última
    }

    public boolean takeMedication(int ag, String drug) {
        // Primero verificar si está caducado
        if (isMedicationExpired(drug, ag)) {
            System.out.println("Medicamento " + drug + " estaba caducado - ya repuesto");
        }
        
        if(ag == 0 ){ // Robot
            if (isCabinetOpen() && getAvailableMedication(drug) > 0) {
                reduceAvailableMedication(drug);
                carryingMedicamentos++;
                return true;
            } else {
                if (isCabinetOpen()) {
                    System.out.println("The cabinet is opened. ");
                }
                if (getAvailableMedication(drug) > 0) {
                    System.out.println("The cabinet has enough drug. ");
                }
                if (carryingMedicamentos == 0) {
                    System.out.println("The robot is not carrying a Drug. ");
                }
                return false;
            }
        } else if (ag == 2) { // Auxiliar
            if (getAvailableMedication(drug) > 0) {
                reduceAvailableMedication(drug);
                carryingMedicamentos++;
                System.out.println("Auxiliar entregando medicina al robot. Robot ahora lleva: " + carryingMedicamentos);
                return true;
            }
        } else { // Owner
            if (getAvailableMedication(drug) > 0) {
                reduceAvailableMedication(drug);
                return true;
            }
        }
        return false;
    }

    public boolean darMedicamento() {
            carryingMedicamentos = 1;
            return true;
        
    }

    public boolean handInMedicamento(int ag) {
        if(ag == 0){
            if (carryingMedicamentos > 0) {
                carryingMedicamentos--;
                return true;
            } else {
                return false;
            }
        }else{
            return true;
        }
    }

    public boolean comprobarConsumo(String medicamento, int num) {
        return getAvailableMedication(medicamento) == num - 1;
    }

    public Location getLocation(String loc) {
        Location dest = null;
        switch (loc) {
            case "fridge":
                dest = lFridge;
                break;
            case "cabinet":
                dest = lMedCabinet;
                break;
            case "pickup":
                dest = lPickup;
                break;
            case "bateriasAux":
                dest = lBateriasAux;
                break;
            case "robot":
                dest = getAgPos(ROBOT_ID);
                break;
            case "auxiliar":
                dest = getAgPos(AUXILIAR_ID);
                break;
            case "owner":
                dest = getAgPos(OWNER_ID);
                break;
            case "chair1":
                dest = lChair1;
                break;
            case "chair2":
                dest = lChair2;
                break;
            case "chair3":
                dest = lChair3;
                break;
            case "chair4":
                dest = lChair4;
                break;
            case "bed1":
                dest = lBed1;
                break;
            case "bed2":
                dest = lBed2;
                break;
            case "bed3":
                dest = lBed3;
                break;
            case "sofa":
                dest = lSofa;
                break;
            case "washer":
                dest = lWasher;
                break;
            case "table":
                dest = lTable;
                break;
            case "doorBed1":
                dest = lDoorBed1;
                break;
            case "doorBed2":
                dest = lDoorBed2;
                break;
            case "doorBed3":
                dest = lDoorBed3;
                break;
            case "doorKit1":
                dest = lDoorKit1;
                break;
            case "doorKit2":
                dest = lDoorKit2;
                break;
            case "doorSal1":
                dest = lDoorSal1;
                break;
            case "doorSal2":
                dest = lDoorSal2;
                break;
            case "doorBath1":
                dest = lDoorBath1;
                break;
            case "doorBath2":
                dest = lDoorBath2;
                break;
            case "charger":
                dest = lCargadorRobot;
                break;
        }
        return dest;
    }

    

    public boolean addMedication(String medicamento, int qtd) {
        Medication med = medications.get(medicamento);
        if (med != null) {
            med.replenish(qtd);
        } else {
            med = new Medication(medicamento, qtd);
            medications.put(medicamento, med);
        }
        return true;
    }

    public List<String> getOwnerMedicamentos() {
        return ownerMedicamentos;
    }

    /**
     * Elimina un medicamento de la lista del propietario
     * 
     * @param medicamento Nombre del medicamento a eliminar
     */
    public void removeOwnerMedicamento(String medicamento) {
        ownerMedicamentos.remove(medicamento);
    }

    /**
     * Añade un medicamento a la lista del propietario
     * 
     * @param medicamento Nombre del medicamento a añadir
     */
    public void addOwnerMedicamento(String medicamento) {
        ownerMedicamentos.add(medicamento);
    }

    /**
     * Obtiene la cantidad de medicamentos que está transportando el robot
     */
    public int getCarryingMedicamentos() {
        return carryingMedicamentos;
    }

    /**
     * Verifica si el gabinete de medicamentos está abierto
     */
    public boolean isCabinetOpen() {
        return cabinetOpen;
    }



    /**
     * Obtiene el tamaño de la cuadrícula
     */
    public int getGridSize() {
        return GridSize;
    }

    // Getters para las ubicaciones
    public Location getlSofa() {
        return lSofa;
    }

    public Location getlChair1() {
        return lChair1;
    }

    public Location getlChair2() {
        return lChair2;
    }

    public Location getlChair3() {
        return lChair3;
    }

    public Location getlChair4() {
        return lChair4;
    }

    public Location getlWasher() {
        return lWasher;
    }

    public Location getlFridge() {
        return lFridge;
    }

    public Location getlTable() {
        return lTable;
    }

    public Location getlBed1() {
        return lBed1;
    }

    public Location getlBed2() {
        return lBed2;
    }

    public Location getlBed3() {
        return lBed3;
    }

    public Location getlMedCabinet() {
        return lMedCabinet;
    }

    // Métodos relacionados con la batería

    /**
     * Obtiene el nivel de batería de un agente
     * @param agentId ID del agente (0: robot, 2: auxiliar)
     * @return Nivel de batería actual
     */
    public int getBateriaRobot(int agentId) {
        if (agentId == 0) {
            return bateriaRobot;
        } else if (agentId == 2) {
            return bateriaAux;
        }
        return 0;
    }

    /**
     * Verifica si un agente está cargando su batería
     * @param agentId ID del agente (0: robot, 2: auxiliar)
     * @return true si está cargando, false en caso contrario
     */
    public boolean estaCargando(int agentId) {
        if (agentId == 0) {
            return estaCargandoR;
        } else if (agentId == 2) {
            return estaCargandoA;
        }
        return false;
    }

    public boolean puedeCargarBateria(int ag) {
        if (agenteCargando != -1 && agenteCargando != ag) {
            String nombreAgente = (agenteCargando == 0) ? "robot" : "auxiliar";
            System.out.println("Esperando por " + nombreAgente + " para cargar");
            return false;
        }
        return true;
    }

    /**
     * Inicia el proceso de carga de batería para un agente (no-bloqueante)
     * @param agentId ID del agente (0: robot, 2: auxiliar)
     * @param horaActual Hora actual del sistema simulado
     * @return true si se inició la carga, false si no se pudo iniciar
     */
    public boolean cargarBateria(int ag, int horaActual) {
        if (ag == 0) {
            if (estaCargandoR) {
                return false; // Ya está cargando
            }
            
            int bateriaFaltante = MAX_BATTERY_ROBOT - bateriaRobot;
            if (bateriaFaltante == 0) {
                return true; // Ya está completa
            }
            
            // OPCIÓN C SIMPLIFICADA: Solo almacenar datos básicos, el tiempo se calcula dinámicamente
            agenteCargando = 0;
            estaCargandoR = true;
            horaInicioCarga.put(0, horaActual);
            bateriaInicial.put(0, bateriaRobot);
            
            // Calcular tiempo estimado para logging (no almacenar)
            float tiempoEstimado = (float) bateriaFaltante / MAX_BATTERY_ROBOT;
            String tiempoTexto;
            if (tiempoEstimado < 0.1) {
                int minutos = (int)(tiempoEstimado * 60);
                tiempoTexto = minutos + " minutos";
            } else {
                tiempoTexto = String.format("%.1f", tiempoEstimado) + " horas";
            }
            System.out.println("Robot: Iniciando carga. Batería actual: " + bateriaRobot + "/" + MAX_BATTERY_ROBOT + 
                             ". Tiempo estimado: " + tiempoTexto);
            return true;
            
        } else if (ag == 2) {
            if (estaCargandoA) {
                return false; // Ya está cargando
            }
            
            int bateriaFaltante = MAX_BATTERY_AUX - bateriaAux;
            if (bateriaFaltante == 0) {
                return true; // Ya está completa
            }
            
            // OPCIÓN C SIMPLIFICADA: Solo almacenar datos básicos, el tiempo se calcula dinámicamente
            agenteCargando = 2;
            estaCargandoA = true;
            horaInicioCarga.put(2, horaActual);
            bateriaInicial.put(2, bateriaAux);
            
            // Calcular tiempo estimado para logging (no almacenar)
            float tiempoEstimado = (float) bateriaFaltante / MAX_BATTERY_AUX;
            String tiempoTexto;
            if (tiempoEstimado < 0.1) {
                int minutos = (int)(tiempoEstimado * 60);
                tiempoTexto = minutos + " minutos";
            } else {
                tiempoTexto = String.format("%.1f", tiempoEstimado) + " horas";
            }
            System.out.println("Auxiliar: Iniciando carga. Batería actual: " + bateriaAux + "/" + MAX_BATTERY_AUX + 
                             ". Tiempo estimado: " + tiempoTexto);
            return true;
        }
        return false;
    }
    
    /**
     * Método de compatibilidad para llamadas sin hora actual
     */
    public boolean cargarBateria(int ag) {
        return cargarBateria(ag, 0); // Usar hora 0 por defecto, se actualizará en siguiente ciclo
    }
    
    /**
     * Método para carga parcial de batería con seguimiento de penalizaciones
     */
    public boolean cargarBateriaParcial(int agente, int energiaDeseada, int horaActual) {
        if (agente != ROBOT_ID && agente != AUXILIAR_ID) {
            return false; // Solo robots pueden cargar batería
        }
        
        int energiaMaxima = energiaMaximaPorAgente.get(agente);
        int energiaActual = getBateriaRobot(agente);
        
        // Validar que energía deseada no exceda máxima
        energiaDeseada = Math.min(energiaDeseada, energiaMaxima);
        
        // Si ya tiene suficiente energía, no hacer nada
        if (energiaActual >= energiaDeseada) {
            System.out.println("Agente " + agente + " ya tiene suficiente energía: " + energiaActual + "/" + energiaDeseada);
            return true;
        }
        
        // Verificar disponibilidad del cargador
        if (!puedeCargarBateria(agente)) {
            return false;
        }
        
        // Determinar si es carga parcial
        boolean esParcial = (energiaDeseada < energiaMaxima);
        
        if (esParcial) {
            // Incrementar contador de cargas parciales
            int cargas = cargasParcialesPorAgente.get(agente);
            cargasParcialesPorAgente.put(agente, cargas + 1);
            
            String nombreAgente = (agente == ROBOT_ID) ? "Robot" : "Auxiliar";
            System.out.println(nombreAgente + ": Carga parcial #" + (cargas + 1) + " hacia " + energiaDeseada + "/" + energiaMaxima);
            
            // Aplicar penalización si procede (después de completar esta carga)
            if (cargas + 1 >= 3) {
                aplicarPenalizacionCargaParcial(agente);
            }
        }
        
        // Configurar energía objetivo para esta carga
        energiaObjetivoPorAgente.put(agente, energiaDeseada);
        
        // Iniciar proceso de carga
        return iniciarCargaConObjetivo(agente, energiaDeseada, horaActual);
    }
    
    /**
     * Aplica penalización por cargas parciales excesivas
     */
    private void aplicarPenalizacionCargaParcial(int agente) {
        int energiaActual = energiaMaximaPorAgente.get(agente);
        int nuevaEnergia = (int)(energiaActual * 0.9); // Reducir 10%
        energiaMaximaPorAgente.put(agente, nuevaEnergia);
        cargasParcialesPorAgente.put(agente, 0); // Reset contador
        
        String nombreAgente = (agente == ROBOT_ID) ? "Robot" : "Auxiliar";
        System.out.println("¡PENALIZACIÓN! " + nombreAgente + ": Nueva energía máxima: " + nuevaEnergia + 
                          " (reducida 10% por cargas parciales excesivas)");
    }
    
    /**
     * Inicia carga con objetivo específico
     */
    private boolean iniciarCargaConObjetivo(int agente, int energiaObjetivo, int horaActual) {
        int energiaActual = getBateriaRobot(agente);
        
        if (agente == ROBOT_ID) {
            if (estaCargandoR) {
                return false; // Ya está cargando
            }
            
            agenteCargando = 0;
            estaCargandoR = true;
            horaInicioCarga.put(0, horaActual);
            bateriaInicial.put(0, energiaActual);
            
            int energiaFaltante = energiaObjetivo - energiaActual;
            int energiaMaxima = energiaMaximaPorAgente.get(agente);
            float tiempoEstimado = (float) energiaFaltante / energiaMaxima;
            String tiempoTexto = String.format("%.1f", tiempoEstimado);
            
            System.out.println("Robot: Iniciando carga hacia " + energiaObjetivo + 
                             ". Batería actual: " + energiaActual + "/" + energiaMaxima + 
                             ". Tiempo estimado: " + tiempoTexto + " horas");
            return true;
            
        } else if (agente == AUXILIAR_ID) {
            if (estaCargandoA) {
                return false; // Ya está cargando
            }
            
            agenteCargando = 2;
            estaCargandoA = true;
            horaInicioCarga.put(2, horaActual);
            bateriaInicial.put(2, energiaActual);
            
            int energiaFaltante = energiaObjetivo - energiaActual;
            int energiaMaxima = energiaMaximaPorAgente.get(agente);
            float tiempoEstimado = (float) energiaFaltante / energiaMaxima;
            String tiempoTexto = String.format("%.1f", tiempoEstimado);
            
            System.out.println("Auxiliar: Iniciando carga hacia " + energiaObjetivo + 
                             ". Batería actual: " + energiaActual + "/" + energiaMaxima + 
                             ". Tiempo estimado: " + tiempoTexto + " horas");
            return true;
        }
        
        return false;
    }

    /**
     * OPCIÓN C SIMPLIFICADA: Actualiza el estado de carga basado en tiempo simulado
     * Algoritmo directo sin variables intermedias
     */
    public void actualizarCarga(int horaActual) {
        // Actualizar carga del robot
        if (estaCargandoR && horaInicioCarga.containsKey(0)) {
            actualizarCargaAgente(0, horaActual);
        }
        
        // Actualizar carga del auxiliar
        if (estaCargandoA && horaInicioCarga.containsKey(2)) {
            actualizarCargaAgente(2, horaActual);
        }
    }
    
    /**
     * OPCIÓN C SIMPLIFICADA: Actualiza la carga de un agente con cálculo directo
     * Modificado para soportar carga parcial
     */
    private void actualizarCargaAgente(int agente, int horaActual) {
        int horaInicio = horaInicioCarga.get(agente);
        int bateriaInicio = bateriaInicial.get(agente);
        
        // Usar energía objetivo si está disponible, sino usar máxima
        int energiaObjetivo = energiaObjetivoPorAgente.getOrDefault(agente, 
            (agente == 0) ? MAX_BATTERY_ROBOT : MAX_BATTERY_AUX);
        int energiaMaxima = energiaMaximaPorAgente.get(agente);
        
        // Calcular tiempo transcurrido (manejando paso de medianoche)
        float horasTranscurridas = calcularHorasTranscurridas(horaInicio, horaActual);
        
        // CÁLCULO DIRECTO PROPORCIONAL: tiempo necesario = % batería faltante respecto a máxima
        int bateriaFaltante = energiaObjetivo - bateriaInicio;
        float tiempoNecesario = (float)bateriaFaltante / energiaMaxima; // Porcentaje faltante
        
        if (horasTranscurridas >= tiempoNecesario) {
            // Carga completada
            finalizarCarga(agente, energiaObjetivo);
        } else {
            // Carga en progreso - actualizar batería proporcionalmente
            float progreso = horasTranscurridas / tiempoNecesario;
            int nuevaBateria = bateriaInicio + (int)(bateriaFaltante * progreso);
            setBateria(agente, nuevaBateria);
        }
    }
    
    /**
     * Finaliza el proceso de carga de un agente
     */
    private void finalizarCarga(int agente, int energiaAlcanzada) {
        setBateria(agente, energiaAlcanzada);
        
        int energiaMaxima = energiaMaximaPorAgente.get(agente);
        
        if (agente == 0) {
            estaCargandoR = false;
            System.out.println("Robot: Carga completada. Batería: " + energiaAlcanzada + "/" + energiaMaxima);
        } else if (agente == 2) {
            estaCargandoA = false;
            System.out.println("Auxiliar: Carga completada. Batería: " + energiaAlcanzada + "/" + energiaMaxima);
        }
        
        // Limpiar datos de tracking
        horaInicioCarga.remove(agente);
        bateriaInicial.remove(agente);
        energiaObjetivoPorAgente.remove(agente);
        agenteCargando = -1;
    }
    
    /**
     * Establece la batería de un agente
     */
    private void setBateria(int agente, int valor) {
        if (agente == 0) {
            bateriaRobot = valor;
        } else if (agente == 2) {
            bateriaAux = valor;
        }
    }
    
    /**
     * Calcula horas transcurridas manejando medianoche
     */
    private float calcularHorasTranscurridas(int horaInicio, int horaActual) {
        if (horaActual >= horaInicio) {
            return horaActual - horaInicio;
        } else {
            // Paso de medianoche: de horaInicio hasta 24, luego de 0 hasta horaActual
            return (24 - horaInicio) + horaActual;
        }
    }

    /**
     * Reduce el nivel de batería de un agente
     * @param agentId ID del agente (0: robot, 2: auxiliar)
     * @param coste Cantidad de batería a reducir
     * @return true si se redujo la batería, false en caso contrario
     */
    public boolean reducirBateria(int agentId, int coste) {
        if (agentId == 0) {
            if (bateriaRobot >= coste) {
                bateriaRobot -= coste;
                return true;
            }
        } else if (agentId == 2) {
            if (bateriaAux >= coste) {
                bateriaAux -= coste;
                return true;
            }
        }
        return false;
    }

    /**
     * Verifica si un agente tiene suficiente batería para moverse a un destino
     * @param agentId ID del agente (0: robot, 2: auxiliar)
     * @param dest Destino al que se quiere mover
     * @return true si tiene suficiente batería, false en caso contrario
     */
    public boolean comprobarBateria(int ag, Location dest) {
        if (ag == 1) {
            return true; // El propietario no necesita comprobaciones de batería
        }
        
        Location agPos = getAgPos(ag);
        Location cargador = lCargadorRobot;
        int bateriaActual = (ag == 0) ? bateriaRobot : bateriaAux;
        
        // Calcular ruta al destino
        AStar pathToDest = new AStar(this, ag, agPos, dest);
        int costToDest = pathToDest.path.size();
        
        // Si el destino es el cargador, solo necesitamos verificar si podemos llegar
        if (dest.equals(cargador)) {
            int margenSeguridad = 5; // Reserva para evitar situaciones límite
            if (costToDest + margenSeguridad <= bateriaActual) {
                // NOTA: La batería se consume en moveTowards(), no aquí
                return true;
            }
            return false;
        }
        
        // Calcular ruta desde el destino al cargador
        AStar pathToCharger = new AStar(this, ag, dest, cargador);
        int costToCharger = pathToCharger.path.size();
        
        // Coste total con margen de seguridad del 30%
        int costeTotal = (int)((costToDest + costToCharger) * 1.5);
        
        // Verificar si tenemos suficiente batería
        if (costeTotal <= bateriaActual) {
            // NOTA: La batería se consume en moveTowards(), no aquí
            return true;
        }
        return false;
    }
    public boolean comprobarBateriaRepuesto(){
        Location auxPos = getAgPos(AUXILIAR_ID); // Posición actual del auxiliar
        Location robotPos = getAgPos(ROBOT_ID); // Posición del robot
        Location pickUp = lPickup;
        Location cargador = lCargadorRobot;
        Location cabinete = lMedCabinet;
        int bateriaActual = bateriaAux;
        
        // Calcular ruta del auxiliar al punto de recogida
        AStar pathToPickup = new AStar(this, 2, auxPos, pickUp);
        int costToPickup = pathToPickup.path.size();
        
        // Calcular ruta del punto de recogida al cargador
        AStar pathToCabinete = new AStar(this, 2, pickUp, cabinete);
        int costToCabinete = pathToCabinete.path.size();
        
        AStar pathToRobot = new AStar(this, 0, cabinete, robotPos);
        int costToRobot = pathToRobot.path.size();

        AStar pathToCharger = new AStar(this, 0, robotPos, cargador);
        int costToCharger = pathToCharger.path.size();
        
        // Coste total con margen de seguridad del 30%
        int costeTotal = (int)((costToCabinete + costToRobot + costToCharger + costToPickup) * 1.2);
        
        // Verificar si el auxiliar tiene suficiente batería
        if (costeTotal <= bateriaActual) {
            return true;
        }
        return false;


    }

    public boolean comprobarBateriaAuxiliar() {
        Location auxPos = getAgPos(AUXILIAR_ID); // Posición actual del auxiliar
        Location robotPos = getAgPos(ROBOT_ID); // Posición del robot
        Location cargador = lCargadorRobot;
        int bateriaActual = bateriaAux;
        
        // Calcular ruta del auxiliar al gabinete
        AStar pathToCabinet = new AStar(this, 2, auxPos, lMedCabinet);
        int costToCabinet = pathToCabinet.path.size();
        
        // Calcular ruta del gabinete al robot
        AStar pathToRobot = new AStar(this, 2, lMedCabinet, robotPos);
        int costToRobot = pathToRobot.path.size();
        
        // Calcular ruta del robot al cargador
        AStar pathToCharger = new AStar(this, 2, robotPos, cargador);
        int costToCharger = pathToCharger.path.size();
        
        // Coste total con margen de seguridad del 30%
        int costeTotal = (int)((costToCabinet + costToRobot + costToCharger) * 1.2);
        
        // Verificar si el auxiliar tiene suficiente batería
        if (costeTotal <= bateriaActual) {
            return true;
        }
        return false;
    }

    // Método para verificar si un medicamento está caducado
    public boolean isMedicationExpired(String medication, int agentId) {
        Medication med = medications.get(medication);
        if (med != null && med.isExpired()) {
            System.out.println("### SIMULACIÓN DE PRUEBA ###");
            System.out.println("Medicamento " + medication + " está caducado - se requiere reposición");
            
            // Notificar caducidad según el agente
            if (agentId == 1) {
                System.out.println("[owner] detectó que " + medication + " está caducado");
            } else if (agentId == 2) {
                System.out.println("[auxiliar] detectó que " + medication + " está caducado");
            }
            
            return true;
        }
        return false;
    }

    // Mantener el método original para compatibilidad con código existente
    public boolean isMedicationExpired(String medication) {
        // Por defecto, asumimos que es el robot quien verifica (agentId = 0)
        return isMedicationExpired(medication, 0);
    }

    // Método para reponer medicamentos caducados
    public void reponerMedicamentoCaducado(String medicamento) {
        Medication med = medications.get(medicamento);
        if (med != null) {
            med.replenish(20);
            System.out.println("Medicamento " + medicamento + " ha sido repuesto: nueva fecha de caducidad establecida para " + med.getExpirationDate());
        } else {
            // Create new medication if doesn't exist
            med = new Medication(medicamento, 20);
            medications.put(medicamento, med);
            System.out.println("Medicamento " + medicamento + " ha sido repuesto: nueva fecha de caducidad establecida para " + med.getExpirationDate());
        }
    }

    // Método para resetear estado de caducidad 
    public void resetExpiredStatus(String medicamento) {
        Medication med = medications.get(medicamento);
        if (med != null) {
            med.resetExpiration();
            System.out.println("Estado de caducidad de " + medicamento + " ha sido restablecido para " + med.getExpirationDate());
        } else {
            // Create new medication if doesn't exist
            med = new Medication(medicamento, 20);
            medications.put(medicamento, med);
            System.out.println("Estado de caducidad de " + medicamento + " ha sido restablecido para " + med.getExpirationDate());
        }
    }

    // Generic method to get medication by name - replaces individual getters
    public Medication getMedication(String medicationName) {
        return medications.get(medicationName);
    }
    
    /**
     * Getters para sistema de cargas parciales
     */
    public int getEnergiaMaxima(int agente) {
        return energiaMaximaPorAgente.getOrDefault(agente, 
            agente == ROBOT_ID ? MAX_BATTERY_ROBOT : MAX_BATTERY_AUX);
    }
    
    public int getCargasParciales(int agente) {
        return cargasParcialesPorAgente.getOrDefault(agente, 0);
    }
    
    public int getEnergiaObjetivo(int agente) {
        return energiaObjetivoPorAgente.getOrDefault(agente, getEnergiaMaxima(agente));
    }
    
    // Añadir los getters individuales usando el HashMap (maintained for compatibility)
    public int getAvailableParacetamol() {
        return getAvailableMedication("paracetamol");
    }

    public int getAvailableIbuprofeno() {
        return getAvailableMedication("ibuprofeno");
    }

    public int getAvailableLorazepam() {
        return getAvailableMedication("lorazepam");
    }

    public int getAvailableAspirina() {
        return getAvailableMedication("aspirina");
    }

    public int getAvailableFent() {
        return getAvailableMedication("fent");
    }

    /**
     * Obtiene el número de baterías auxiliares disponibles
     */
    public int getBateriasAuxDisponibles() {
        return bateriasAuxDisponibles;
    }

    /**
     * Reduce el número de baterías auxiliares disponibles
     */
    public boolean tomarBateriaAux() {
        if (bateriasAuxDisponibles > 0) {
            bateriasAuxDisponibles--;
            return true;
        }
        return false;
    }

    /**
     * Añade batería auxiliar al auxiliar
     * @param agentId ID del agente auxiliar (debe ser 2)
     * @return true si se añadió la batería
     */
    public boolean addBateriaAux(int agentId) {
        if (agentId == 2) {
            bateriaAux += BATERIA_AUX_CAPACITY;
            return true;
        }
        if (agentId == 0) {
            bateriaRobot += BATERIA_AUX_CAPACITY;
            return true;
        }
        return false;
    }
}