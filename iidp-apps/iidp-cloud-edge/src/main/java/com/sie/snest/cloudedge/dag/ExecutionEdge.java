package com.sie.snest.cloudedge.dag;

import org.jgrapht.graph.DefaultEdge;

/**
 * @Description 后续扩展为带条件的边,需要重新hashCode和equals方法
 * @Author kinven
 * @Date 2024/5/10 17:17
 */
public class ExecutionEdge extends DefaultEdge {

    public ExecutionEdge() {
        super();
    }

    public Object getSource() {
        return super.getSource();
    }

    public Object getTarget() {
        return super.getTarget();
    }

    @Override
    public int hashCode()
    {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((getSource() == null) ? 0 : getSource().hashCode());
        result = prime * result + ((getTarget() == null) ? 0 : getTarget().hashCode());
        return result;
    }

    @Override
    public boolean equals(Object obj)
    {
        if (this == obj)
            return true;
        if (obj == null)
            return false;
        if (getClass() != obj.getClass())
            return false;
        ExecutionEdge other = (ExecutionEdge) obj;
        if (getSource() == null) {
            if (other.getSource() != null)
                return false;
        } else if (!getSource().equals(other.getSource()))
            return false;
        if (getTarget() == null) {
            if (other.getTarget() != null)
                return false;
        } else if (!getTarget().equals(other.getTarget()))
            return false;
        return true;
    }
}
