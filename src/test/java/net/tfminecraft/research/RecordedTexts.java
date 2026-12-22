package net.tfminecraft.research;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mockStatic;

import org.bukkit.command.CommandSender;
import org.mockito.MockedStatic;
import org.mockito.invocation.InvocationOnMock;

import net.tfminecraft.tlibs.feedback.Arg;

/**
 * Hands a mocked player the key of every sent text, followed by the wording when it has placeholders. Fails when the
 * shipped text is missing or a placeholder stays empty.
 */
public final class RecordedTexts {

    private RecordedTexts() {}

    public static MockedStatic<Texts> record() {
        return mockStatic(Texts.class, call -> call.getMethod().getName().equals("send") ? send(call) : call.callRealMethod());
    }

    private static Object send(InvocationOnMock call) {
        CommandSender to = (CommandSender) call.getRawArguments()[0];
        String key = (String) call.getRawArguments()[1];
        Arg[] args = (Arg[]) call.getRawArguments()[2];
        String plain = Texts.get(key, args).plain();
        assertFalse(plain.isBlank() || plain.contains("{"), key + ": " + plain);
        to.sendMessage(args.length == 0 ? key : key + " " + plain);
        return null;
    }
}
