package cn.wangguan.commandhelper.model;

import cn.wangguan.commandhelper.ClientActions;
import com.mojang.brigadier.CommandDispatcher;
import org.junit.jupiter.api.Test;
import static com.mojang.brigadier.builder.LiteralArgumentBuilder.literal;
import static org.junit.jupiter.api.Assertions.*;

class CommandParseTest {
    @Test void directAndRedirectedCommandsAreBothExecutable()throws Exception{
        CommandDispatcher<Object> dispatcher=new CommandDispatcher<>();
        var time=dispatcher.register(literal("time").then(literal("day").executes(ctx->1)));
        var alias=dispatcher.register(literal("minecraft:time").redirect(time));
        dispatcher.register(literal("anotherAlias").redirect(alias));
        assertTrue(ClientActions.complete(dispatcher.parse("time day",new Object())));
        assertTrue(ClientActions.complete(dispatcher.parse("minecraft:time day",new Object())));
        assertEquals(1,dispatcher.execute("time day",new Object()));
        assertEquals(1,dispatcher.execute("minecraft:time day",new Object()));
        // Brigadier itself does not follow a redirect-to-redirect with no child path.
        assertThrows(com.mojang.brigadier.exceptions.CommandSyntaxException.class,()->dispatcher.execute("anotherAlias day",new Object()));
        assertFalse(ClientActions.complete(dispatcher.parse("anotherAlias day",new Object())));
    }
    @Test void missingArgumentsAndTrailingInputAreNotExecutable(){
        CommandDispatcher<Object> dispatcher=new CommandDispatcher<>();
        var time=dispatcher.register(literal("time").then(literal("day").executes(ctx->1)));
        dispatcher.register(literal("alias").redirect(time));
        assertFalse(ClientActions.complete(dispatcher.parse("time",new Object())));
        assertFalse(ClientActions.complete(dispatcher.parse("alias",new Object())));
        assertFalse(ClientActions.complete(dispatcher.parse("alias day unexpected",new Object())));
        assertFalse(ClientActions.complete(dispatcher.parse("unknown",new Object())));
    }
}
