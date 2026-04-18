from pathlib import Path
import re
root = Path('backend/execution-layer')
modified = []
for path in root.rglob('*.java'):
    text = path.read_text(encoding='utf-8')
    if 'import lombok.extern.slf4j.Slf4j;' not in text:
        continue
    new_text = text.replace('import lombok.extern.slf4j.Slf4j;', 'import org.slf4j.Logger;\nimport org.slf4j.LoggerFactory;')
    new_text = new_text.replace('@Slf4j\n', '')
    class_match = re.search(r'public\s+(?:final\s+|abstract\s+)?class\s+(\w+)', new_text)
    if class_match:
        class_name = class_match.group(1)
        pattern = r'(public\s+(?:final\s+|abstract\s+)?class\s+' + re.escape(class_name) + r'[^\{]*\{\s*)'
        m = re.search(pattern, new_text)
        if m:
            insert_pos = m.end()
            new_text = new_text[:insert_pos] + f"\n    private static final Logger log = LoggerFactory.getLogger({class_name}.class);\n" + new_text[insert_pos:]
        else:
            print('WARNING: Could not find open brace for', path)
    else:
        print('WARNING: No class name found in', path)
    if new_text != text:
        path.write_text(new_text, encoding='utf-8')
        modified.append(str(path))
print('Modified files:')
for f in modified:
    print(f)
