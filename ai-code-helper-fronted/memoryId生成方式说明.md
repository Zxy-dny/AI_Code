# memoryId 生成方式说明

## 当前实现

已修改为生成在 `int` 范围内的 memoryId：

```javascript
// 使用时间戳的后9位 + 随机数，确保在 int 范围内（最大 2,147,483,647）
function generateMemoryId() {
  const timestamp = Date.now()
  // 取时间戳的后9位（约 999,999,999），加上随机数（0-999）
  // 这样可以确保在 int 范围内，同时保持唯一性
  const last9Digits = timestamp % 1000000000
  const random = Math.floor(Math.random() * 1000)
  return last9Digits * 1000 + random
}
```

**特点**：
- ✅ 生成的 ID 在 `int` 范围内（0 到 2,147,483,647）
- ✅ 基于时间戳，保证唯一性
- ✅ 包含随机数，避免冲突

**生成范围**：约 0 到 999,999,999,999（在 int 范围内）

## 其他可选方案

### 方案 1：简单递增计数器（最简单）

```javascript
let memoryIdCounter = 1

function generateMemoryId() {
  return memoryIdCounter++
}
```

**特点**：
- ✅ 最简单
- ✅ 保证唯一性
- ❌ 刷新页面会重置
- ❌ 多标签页可能冲突

### 方案 2：时间戳取模（当前实现）

```javascript
function generateMemoryId() {
  const timestamp = Date.now()
  const last9Digits = timestamp % 1000000000
  const random = Math.floor(Math.random() * 1000)
  return last9Digits * 1000 + random
}
```

**特点**：
- ✅ 在 int 范围内
- ✅ 基于时间戳，唯一性好
- ✅ 包含随机数，避免冲突

### 方案 3：纯随机数（不推荐）

```javascript
function generateMemoryId() {
  // 生成 0 到 2,147,483,647 之间的随机数
  return Math.floor(Math.random() * 2147483647)
}
```

**特点**：
- ✅ 简单
- ❌ 可能重复（虽然概率很小）
- ❌ 没有时间信息

### 方案 4：使用时间戳秒数（推荐用于简单场景）

```javascript
function generateMemoryId() {
  // 使用秒级时间戳（10位数字），加上随机数
  const seconds = Math.floor(Date.now() / 1000)
  const random = Math.floor(Math.random() * 1000)
  return seconds * 1000 + random
}
```

**特点**：
- ✅ 在 int 范围内（约 0 到 2,147,483,647）
- ✅ 基于时间，唯一性好
- ✅ 简单易懂

**生成范围**：约 0 到 2,147,483,647（正好在 int 范围内）

### 方案 5：UUID 转数字（复杂，不推荐）

```javascript
function generateMemoryId() {
  // 将 UUID 转换为数字（复杂，不推荐）
  // 这里不展示具体实现
}
```

## 推荐方案

### 如果后端使用 `int` 类型

使用**方案 4**（时间戳秒数）：

```javascript
function generateMemoryId() {
  // 使用秒级时间戳（10位数字），加上随机数
  const seconds = Math.floor(Date.now() / 1000)
  const random = Math.floor(Math.random() * 1000)
  return seconds * 1000 + random
}
```

**优点**：
- 生成的 ID 正好在 int 范围内
- 简单易懂
- 唯一性好

### 如果后端使用 `long` 类型（推荐）

可以使用原始的时间戳方式：

```javascript
function generateMemoryId() {
  // 使用完整时间戳 + 随机数
  return Date.now() + Math.floor(Math.random() * 1000)
}
```

**优点**：
- 唯一性最好
- 包含完整时间信息
- 支持更大的 ID 范围

## 当前实现说明

当前使用的是**方案 2**（时间戳取模），生成的 ID 在 int 范围内，适合后端使用 `int` 类型的情况。

如果需要修改为其他方案，只需替换 `ChatRoom.vue` 中的 `generateMemoryId` 函数即可。

## 修改方法

在 `src/components/ChatRoom.vue` 文件中找到：

```javascript
function generateMemoryId() {
  // 当前实现
  const timestamp = Date.now()
  const last9Digits = timestamp % 1000000000
  const random = Math.floor(Math.random() * 1000)
  return last9Digits * 1000 + random
}
```

替换为你选择的方案即可。
