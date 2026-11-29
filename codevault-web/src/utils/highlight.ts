// 自研轻量语法高亮 不引第三方库 覆盖 java python frontend 三种语言
// 先转义再按 token 正则上色 输出逐行 html 供阅读器渲染

const KEYWORDS: Record<string, string[]> = {
  java: [
    "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char", "class",
    "const", "continue", "default", "do", "double", "else", "enum", "extends", "final",
    "finally", "float", "for", "goto", "if", "implements", "import", "instanceof", "int",
    "interface", "long", "native", "new", "package", "private", "protected", "public",
    "return", "short", "static", "strictfp", "super", "switch", "synchronized", "this",
    "throw", "throws", "transient", "try", "void", "volatile", "while", "var", "record",
    "sealed", "permits", "yield", "true", "false", "null"
  ],
  python: [
    "False", "None", "True", "and", "as", "assert", "async", "await", "break", "class",
    "continue", "def", "del", "elif", "else", "except", "finally", "for", "from", "global",
    "if", "import", "in", "is", "lambda", "nonlocal", "not", "or", "pass", "raise",
    "return", "try", "while", "with", "yield", "self", "cls"
  ],
  frontend: [
    "const", "let", "var", "function", "return", "if", "else", "for", "while", "import",
    "export", "from", "default", "new", "class", "extends", "super", "this", "typeof",
    "instanceof", "in", "of", "async", "await", "try", "catch", "finally", "throw",
    "switch", "case", "break", "continue", "void", "null", "undefined", "true", "false",
    "interface", "type", "enum", "implements", "readonly", "public", "private", "protected",
    "static", "as", "any", "unknown", "never", "string", "number", "boolean", "object",
    "symbol", "bigint", "ref", "reactive", "computed", "watch", "defineProps", "defineEmits"
  ]
}

export interface HighlightResult {
  html: string
  lines: string[]
}

// 转义 html 特殊字符 防止注入
function escapeHtml(text: string): string {
  return text
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;")
}

// 单行高亮 返回带 span 的 html 片段
function highlightLine(line: string, keywords: string[]): string {
  const regex = /(\/\/.*|#.*|"(?:\\.|[^"\\])*"|'(?:\\.|[^'\\])*'|`(?:\\.|[^`\\])*`|\b\d+(?:\.\d+)?\b|[A-Za-z_][A-Za-z0-9_]*)/g
  let result = ""
  let last = 0
  let match: RegExpExecArray | null
  while ((match = regex.exec(line)) !== null) {
    result += line.slice(last, match.index)
    result += classify(match[0], keywords, line, match.index + match[0].length)
    last = match.index + match[0].length
  }
  result += line.slice(last)
  return result
}

// 判定 token 类型 并包上对应 class
function classify(token: string, keywords: string[], line: string, nextIndex: number): string {
  if (token.startsWith("//") || token.startsWith("#")) {
    return `<span class="tok-comment">${token}</span>`
  }
  if (/^["'`]/.test(token)) {
    return `<span class="tok-string">${token}</span>`
  }
  if (/^\d/.test(token)) {
    return `<span class="tok-number">${token}</span>`
  }
  if (keywords.includes(token)) {
    return `<span class="tok-keyword">${token}</span>`
  }
  // 后面紧跟左括号视为函数或方法调用
  const rest = line.slice(nextIndex)
  if (/^\s*\(/.test(rest)) {
    return `<span class="tok-func">${token}</span>`
  }
  return token
}

// 对外入口 输出整段 html 与逐行 html 数组
export function highlightCode(code: string, lang: string): HighlightResult {
  const keywords = KEYWORDS[lang] || KEYWORDS.frontend
  const escaped = escapeHtml(code)
  const rawLines = escaped.split("\n")
  const lines = rawLines.map((line) => highlightLine(line, keywords))
  return { html: lines.join("\n"), lines }
}
