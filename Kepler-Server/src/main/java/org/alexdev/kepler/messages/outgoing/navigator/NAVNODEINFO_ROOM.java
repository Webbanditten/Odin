package org.alexdev.kepler.messages.outgoing.navigator;

import org.alexdev.kepler.game.room.Room;
import org.alexdev.kepler.messages.types.MessageComposer;
import org.alexdev.kepler.server.netty.streams.NettyResponse;

/**
 * The navigator's answer about one public room instead of a category: what the client asks for before it follows a
 * ROOMFORWARD. The answer has to be the room itself; the client's "Navigator Info Broker" waits for that number and then
 * enters the room, once.
 */
public class NAVNODEINFO_ROOM extends MessageComposer {
    private final boolean hideFull;
    private final Room room;
    private final int parentId;

    public NAVNODEINFO_ROOM(boolean hideFull, Room room, int parentId) {
        this.hideFull = hideFull;
        this.room = room;
        this.parentId = parentId;
    }

    @Override
    public void compose(NettyResponse response) {
        response.writeBool(this.hideFull);
        NAVNODEINFO.writePublicRoom(response, this.room, this.parentId);
    }

    @Override
    public short getHeader() {
        return 220; // "C\\"
    }
}
