-- KEYS[1] 滑动窗口zset（请求记录）
-- ARGV[1] 限流窗口ms 60000
-- ARGV[2] 阈值
-- ARGV[3] now ms

local windowKey = KEYS[1]

local windowMs = tonumber(ARGV[1])
local limit = tonumber(ARGV[2])
local now = tonumber(ARGV[3])

local windowStart = now - windowMs
redis.call('ZREMRANGEBYSCORE', windowKey, 0, windowStart)
local reqCnt = redis.call('ZCARD', windowKey)
if reqCnt < limit then
	redis.call('ZADD', windowKey, now, now .. ":" .. math.random())
	redis.call('EXPIRE', windowKey, windowMs / 1000 + 10)
	return 1
end

return 0
