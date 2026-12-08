local file = io.open(minetest.get_worldpath().."/voxatile.json", "r")
if file then
    local content = file:read("*all")
    file:close()
    local metadata = core.parse_json(content)
    if metadata then
	-- Set player spawn point
	if metadata.spawn then
            -- Beware, coordinates from voxatile.json file are expressed in Voxatile system (Z is vertical)
            local spawn = {
            	x = metadata.spawn.x,
            	y = metadata.spawn.z,
            	z = metadata.spawn.y,
            }
            core.register_on_respawnplayer(function(player) player:set_pos(spawn) end)
            core.register_on_newplayer(function(player) player:set_pos(spawn) end)
        end
    end
end

-- Remove clouds
-- TODO: use set_clouds() to put height according to a metadata
core.register_on_joinplayer(function(player) player:set_sky{ clouds = false } end)

-- This prevents black areas on already generated world parts
-- (mapgen usualy triggers light calculation but there will be no mapgen on blocks we generated)
core.register_on_generated(function(minp, maxp, seed)
    local vm = core.get_mapgen_object("voxelmanip")
    local emin, emax = vm:get_emerged_area()
    vm:set_lighting({day = 15, night = 0}, emin, emax)
    vm:update_liquids()
    vm:write_to_map()
    vm:update_map()
end)
