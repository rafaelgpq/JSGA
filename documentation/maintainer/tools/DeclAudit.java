import com.sun.source.tree.*;
import com.sun.source.doctree.*;
import com.sun.source.util.*;
import javax.tools.*;
import java.nio.file.*;
import java.util.*;
public class DeclAudit {
 public static void main(String[] a) throws Exception {
  Path root=Path.of(a[0]); var files=Files.walk(root).filter(p->p.toString().endsWith(".java")).sorted().toList();
  var compiler=ToolProvider.getSystemJavaCompiler(); try(var fm=compiler.getStandardFileManager(null,null,null)) {
   var task=(JavacTask)compiler.getTask(null,fm,null,List.of("-proc:none"),null,fm.getJavaFileObjectsFromPaths(files));
   var trees=DocTrees.instance(task);
   for(var cu:task.parse()) {
    String path=root.relativize(Path.of(cu.getSourceFile().toUri())).toString();
    new TreePathScanner<Void,Void>() {
     void record(Tree t,String name){ var tp=getCurrentPath(); var d=trees.getDocCommentTree(tp); long pos=trees.getSourcePositions().getStartPosition(cu,t); if(pos<0)return; long line=cu.getLineMap().getLineNumber(pos); String status=d==null?"MISSING":"DOCUMENTED";
       if(d==null && t instanceof VariableTree && tp.getParentPath().getLeaf().getKind()==Tree.Kind.RECORD){ var parent=trees.getDocCommentTree(tp.getParentPath()); if(parent!=null && parent.getBlockTags().stream().anyMatch(x->x instanceof ParamTree pt && !pt.isTypeParameter() && pt.getName().getName().contentEquals(name) && !pt.getDescription().isEmpty())) status="RECORD_COMPONENT_PARAM"; }
       System.out.println(path+"\t"+line+"\t"+t.getKind()+"\t"+name.replace('\t',' ')+"\t"+status); }
     @Override public Void visitClass(ClassTree t,Void v){if(!t.getSimpleName().toString().isEmpty())record(t,t.getSimpleName().toString());return super.visitClass(t,v);}
     @Override public Void visitMethod(MethodTree t,Void v){ if(getCurrentPath().getParentPath().getLeaf() instanceof ClassTree c && !c.getSimpleName().toString().isEmpty()) record(t,t.getName().toString()); return super.visitMethod(t,v); }
     @Override public Void visitVariable(VariableTree t,Void v){ if(getCurrentPath().getParentPath().getLeaf() instanceof ClassTree c && !c.getSimpleName().toString().isEmpty()) record(t,t.getName().toString()); return super.visitVariable(t,v); }
    }.scan(cu,null);
   }
  }
 }
}
