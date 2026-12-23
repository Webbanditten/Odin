package org.alexdev.kepler.messages.outgoing.messenger;

import org.alexdev.kepler.game.room.Room;
import org.alexdev.kepler.messages.types.MessageComposer;
import org.alexdev.kepler.server.netty.streams.NettyResponse;

/**
 * Sends the client into a room (see Room.forward). For a public room it doesn't have in its navigator yet, the client
 * asks NAVIGATE for it first.
 */
public class ROOMFORWARD extends MessageComposer {
    private final Room room;

    public ROOMFORWARD(Room room) {
        this.room = room;
    }

    @Override
    public void compose(NettyResponse response) {
        response.writeBool(this.room.isPublicRoom());
        response.writeInt(this.room.getClientId());
    }

    @Override
    public short getHeader() {
        return 286; // "D^"
    }
}
