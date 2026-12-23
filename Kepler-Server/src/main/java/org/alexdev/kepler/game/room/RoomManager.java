package org.alexdev.kepler.game.room;

import org.alexdev.kepler.dao.Storage;
import org.alexdev.kepler.dao.mysql.RoomDao;
import org.alexdev.kepler.dao.mysql.RoomFavouritesDao;
import org.alexdev.kepler.util.config.GameConfiguration;
import org.alexdev.kepler.game.room.handlers.walkways.WalkwaysEntrance;
import org.alexdev.kepler.game.room.handlers.walkways.WalkwaysManager;

import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class RoomManager {
    /**
     * The client has one list of numbers for navigator categories and public rooms, so public rooms are numbered from
     * 1000 there. Only Room.getClientId and getPublicRoomByClientId use this.
     */
    static final int PUBLIC_ROOM_OFFSET = 1000;
    private static RoomManager instance = null;

    private ConcurrentHashMap<Integer, Room> roomMap;

    public RoomManager() {
        this.roomMap = new ConcurrentHashMap<>();
        RoomDao.resetVisitors();
    }

    /**
     * Find a room by its model.
     *
     * @param model the model to find the room by
     * @return the room found, else null
     */
    public Room getRoomByModel(String model) {
        int roomId = RoomDao.getRoomIdByModel(model);
        return getRoomById(roomId);
    }

    /**
     * Find a room by room id.
     *
     * @param roomId the id of the room to find
     * @return the loaded room instance, if successful, else query the db
     */
    public Room getRoomById(int roomId) {
        if (this.roomMap.containsKey(roomId)) {
            return this.roomMap.get(roomId);
        }

        return RoomDao.getRoomById(roomId);
    }

    /**
     * The public room the client means by a number (see Room.getClientId).
     *
     * @return the room, or null when it isn't a public room's number
     */
    public Room getPublicRoomByClientId(int clientId) {
        Room room = clientId > PUBLIC_ROOM_OFFSET ? this.getRoomById(clientId - PUBLIC_ROOM_OFFSET) : null;
        return room != null && room.isPublicRoom() ? room : null;
    }

    /**
     * Check whether the room is active.
     *
     * @param roomId the room id to check
     * @return true, is successful
     */
    public boolean hasRoom(int roomId) {
        return this.roomMap.containsKey(roomId);
    }

    /**
     * Removes a room from the map by room id as key.
     *
     * @param roomId the id of the room to remove
     */
    public void removeRoom(int roomId) {
        this.roomMap.remove(roomId);
    }

    /**
     * Add a room instance to the map.
     *
     * @param room the instance of the room
     */
    public void addRoom(Room room) {
        if (room == null) {
            return;
        }

        if (this.roomMap.containsKey(room.getId())) {
            return;
        }

        this.roomMap.put(room.getData().getId(), room);
    }

    /**
     * Will sort a list of rooms returned by MySQL query and
     * replace any with loaded rooms that it finds.
     *
     * @param queryRooms the list of rooms returned by query
     * @return a possible list of actual loaded rooms
     */
    public List<Room> replaceQueryRooms(List<Room> queryRooms) {
        List<Room> roomList = new ArrayList<>();

        for (Room room : queryRooms) {
            if (this.roomMap.containsKey(room.getId())) {
                roomList.add(this.getRoomById(room.getData().getId()));
            } else {
                roomList.add(room);
            }
        }

        return roomList;
    }

    /**
     * Get a list of favourite rooms by user id
     *
     * @param userId the user to get the favourites for
     * @return the list of favourites
     */
    public List<Room> getFavouriteRooms(int userId) {
        List<Integer> roomIds = RoomFavouritesDao.getFavouriteRooms(userId);
        Collections.reverse(roomIds); // To most recent favourite added at the top

        List<Room> rooms = new ArrayList<>();

        for (int roomId : roomIds) {
            Room room = this.getRoomById(roomId);

            if (room != null) {
                rooms.add(room);
            }
        }

        return rooms;
    }

    /**
     * Get the child rooms by room id - for rooms with walkways.
     *
     * @param room the room to check
     */
    public List<Room> getChildRooms(Room room) {
        List<Room> roomList = new ArrayList<>();

        if (room.isPublicRoom()) {
            getSubRooms(room.getId(), roomList);

            for (Room r : roomList) {
                getSubRooms(r.getId(), roomList);
            }
        }

        return roomList;
    }

    /**
     * Get child rooms, if they have a walkway.
     *
     * @param id the id to check
     * @param roomList the list to add to
     */
    private void getSubRooms(int id, List<Room> roomList) {
        for (WalkwaysEntrance walkway : WalkwaysManager.getInstance().getWalkways()) {
            if (walkway.getRoomTargetId() == id && walkway.getRoomId() != id) {
                if (roomList.stream().noneMatch(r -> r.getId() == walkway.getRoomId()) &&
                        roomList.stream().noneMatch(r -> r.getId() == walkway.getRoomTargetId())) {
                    roomList.add(this.getRoomById(walkway.getRoomId()));
                }
            }
        }
    }

    /**
     * Sort the list of rooms by higher populated rooms appearing first.
     *
     * @param roomList the list of rooms to sort
     */
    public void sortRooms(List<Room> roomList) {
        roomList.sort(Comparator.comparingDouble((Room room) -> room.getData().getTotalVisitorsNow()).reversed());
    }

    /**
     * Sort public rooms for the navigator: busiest first when navigator.public.busiest.first is on (the default), and
     * otherwise, or between rooms with as many visitors, in the order set in Housekeeping > Public rooms.
     *
     * @param roomList the public rooms of one navigator category
     */
    public void sortPublicRooms(List<Room> roomList) {
        Comparator<Room> arranged = Comparator.comparingInt((Room room) -> room.getData().getNavigatorOrder()).thenComparingInt(Room::getId);

        if (GameConfiguration.getInstance().getBoolean("navigator.public.busiest.first")) {
            roomList.sort(Comparator.comparingInt((Room room) -> room.getData().getTotalVisitorsNow()).reversed().thenComparing(arranged));
        } else {
            roomList.sort(arranged);
        }
    }

    /**
     * Get the entire list of rooms.
     *
     * @return the collection of rooms
     */
    public Collection<Room> getRooms() {
        return this.roomMap.values();
    }

    /**
     * Get the instance of {@link RoomManager}
     *
     * @return the instance
     */
    public static RoomManager getInstance() {
        if (instance == null) {
            instance = new RoomManager();
        }

        return instance;
    }
}
