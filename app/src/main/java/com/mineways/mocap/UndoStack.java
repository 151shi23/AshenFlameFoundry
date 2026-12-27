package com.mineways.mocap;

import java.util.ArrayDeque;
import java.util.Deque;

/** 编辑器的撤销/重做栈：快照 = 动画 JSON 文本（与导出的文件完全同源）。 */
public final class UndoStack {

    private final int cap;
    private final Deque<String> undo = new ArrayDeque<String>();
    private final Deque<String> redo = new ArrayDeque<String>();

    public UndoStack() {
        this(30);
    }

    public UndoStack(int cap) {
        this.cap = Math.max(1, cap);
    }

    /** 修改前调用：把当前状态压进撤销栈，并清空重做栈。 */
    public void push(String snapshot) {
        if (snapshot == null) return;
        if (!undo.isEmpty() && undo.peek().equals(snapshot)) return;
        undo.push(snapshot);
        while (undo.size() > cap) undo.removeLast();
        redo.clear();
    }

    public boolean canUndo() {
        return !undo.isEmpty();
    }

    public boolean canRedo() {
        return !redo.isEmpty();
    }

    /** 撤销：传入当前状态，返回上一状态（没有则返回 null）。 */
    public String undo(String current) {
        if (undo.isEmpty()) return null;
        if (current != null) redo.push(current);
        return undo.pop();
    }

    /** 重做：传入当前状态，返回下一状态（没有则返回 null）。 */
    public String redo(String current) {
        if (redo.isEmpty()) return null;
        if (current != null) undo.push(current);
        return redo.pop();
    }

    public void clear() {
        undo.clear();
        redo.clear();
    }

    public int undoSize() {
        return undo.size();
    }

    public int redoSize() {
        return redo.size();
    }
}
