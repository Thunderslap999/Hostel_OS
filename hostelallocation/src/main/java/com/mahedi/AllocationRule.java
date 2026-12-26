package com.mahedi;

/**
 * ABSTRACTION + POLYMORPHISM: every hostel policy is a separate rule object.
 * The engine only talks to this interface, so new policies can be plugged in
 * without touching the engine itself (Open/Closed principle).
 */
public interface AllocationRule {

    /** Short name shown on the Smart Allocation page and in swap refusals. */
    String getName();

    /** True if this rule lets the student move into the room in its current state. */
    boolean allows(Student student, Room room, RoomState state);

    /** Explanation shown when the rule blocks a student. */
    String describeRejection(Student student);
}
