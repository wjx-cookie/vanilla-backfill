package vanillabackfill.content.vegetation;

import net.minecraft.util.StringRepresentable;

/** 26.4 TestBlockMode.java (42 lines): START(0,"start"), LOG(1,"log"),
 *  FAIL(2,"fail"), ACCEPT(3,"accept"). The displayName / detailedMessage
 *  Components only feed the 26.4 test-framework GUI, which 1.21.1 has no
 *  counterpart for; the serialized names and EnumProperty are exact. */
public enum TestBlockMode implements StringRepresentable {
    START("start"), LOG("log"), FAIL("fail"), ACCEPT("accept");

    private final String name;
    TestBlockMode(String name) { this.name = name; }

    @Override
    public String getSerializedName() { return this.name; }
}
