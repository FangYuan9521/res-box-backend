-- KEYS[1] 滑动窗口zset（请求记录）
-- KEYS[2] ban标记key
-- KEYS[3] 违规记录zset（滚动统计违规次数，7天窗口）
-- ARGV[1] 限流窗口ms 60000
-- ARGV[2] 阈值400
-- ARGV[3] now ms
-- ARGV[4] 短封禁 60000ms
-- ARGV[5] 长封禁 86400000ms
-- ARGV[6] 违规阈值10
-- ARGV[7] 违规统计窗口 604800000ms (7天)
local windowKey = KEYS[1]
local banKey = KEYS[2]
local violateKey = KEYS[3]

local windowMs = tonumber(ARGV[1])
local limit = tonumber(ARGV[2])
local now = tonumber(ARGV[3])
local shortBan = tonumber(ARGV[4])
local longBan = tonumber(ARGV[5])
local violateLimit = tonumber(ARGV[6])
local violateWindowMs = tonumber(ARGV[7])

-- 1. 检查是否封禁中
if redis.call('EXISTS', banKey) == 1 then
	return 0
end

-- 2. 请求滑动窗口
local windowStart = now - windowMs
redis.call('ZREMRANGEBYSCORE', windowKey, 0, windowStart)
local reqCnt = redis.call('ZCARD', windowKey)
if reqCnt < limit then
	redis.call('ZADD', windowKey, now, now .. ":" .. math.random())
	redis.call('EXPIRE', windowKey, windowMs / 1000 + 10)
	return 1
end

-- === 触发限流，记录违规 ===
local violateStart = now - violateWindowMs
redis.call('ZREMRANGEBYSCORE', violateKey, 0, violateStart)
-- 写入本次违规记录，value保证唯一
redis.call('ZADD', violateKey, now, now .. ":" .. math.random())
local violateCnt = redis.call('ZCARD', violateKey)
redis.call('EXPIRE', violateKey, violateWindowMs / 1000 + 300)

local banTtl = violateCnt >= violateLimit and longBan or shortBan
redis.call('SET', banKey, '1', 'PX', banTtl)
return 0
