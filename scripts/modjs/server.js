// Dev only, copied into the run folder by modjs_test.py. Every call of the HeirloomFields global, its three events, and our
// recipe types changed from a script. The self test that runs next to it does the harvesting, breeding and milling.
(function () {
  const load = ++global.fieldsLoads;
  const heard = { harvest: 0, bred: 0, processed: 0 };
  const check = (name, ok) => console.log('MODJS-TEST ' + (ok ? 'PASS ' : 'FAIL ') + name + ' (load ' + load + ')');

  ['harvest', 'bred', 'processed'].forEach(name => {
    check('listens to ' + name, HeirloomFields.on(name, e => {
      heard[name]++;
      if (global.fieldsLoads !== load) {
        check('a reload drops the last load\'s ' + name + ' listener', false);
      } else if (heard[name] === 1) {
        check('heard ' + name + ' of ' + e.what() + ', ' + e.stack() + ' at ' + e.pos() + ' in ' + e.level().dimension(), true);
        if (load === 2) {
          check('the startup script heard ' + global.fieldsStartup + ' harvests', global.fieldsStartup > 0);
        }
      }
    }));
  });
  check('there is no event called nothing', !HeirloomFields.on('nothing', e => {}));

  ServerEvents.recipes(event => {
    event.custom({ type: 'heirloomfields:milling', ingredient: 'minecraft:bone', result: { id: 'minecraft:bone_meal', count: 4 } }).id('modjs_test:bone');
    event.custom({ type: 'heirloomfields:breeding', first: 'heirloomfields:cotton_seeds', second: 'heirloomfields:saffron_seeds', result: { id: 'heirloomfields:hops_seeds' } }).id('modjs_test:hops');
    event.remove({ id: 'heirloomfields:campfire_cooking/raisins' });
  });

  // ServerEvents.loaded only comes once, so the checks wait for the data of each load instead
  Utils.runAfter(20, () => {
    const server = Utils.server;
    const level = server.overworld();
    const ids = {};
    server.getRecipeManager().getRecipes().forEach(holder => { ids[String(holder.id().identifier())] = true; });
    check('a script adds milling and breeding recipes', ids['modjs_test:bone'] && ids['modjs_test:hops']);
    check('a script removes one of our recipes', !ids['heirloomfields:campfire_cooking/raisins'] && ids['heirloomfields:smoking/raisins']);

    Utils.runCommand('forceload add 200 200');
    Utils.runCommand('setblock 200 100 200 heirloomfields:rich_farmland[moisture=7] strict');
    Utils.runCommand('setblock 200 101 200 heirloomfields:tomato_crop[stage=2] strict');
    check('setFertility and fertility', HeirloomFields.setFertility(level, 200, 100, 200, 64) && HeirloomFields.fertility(level, 200, 100, 200) === 64);
    check('fertility off farmland is -1', HeirloomFields.fertility(level, 200, 90, 200) === -1 && !HeirloomFields.setFertility(level, 200, 90, 200, 5));
    check('crop and stage', String(HeirloomFields.crop(level, 200, 101, 200)) === 'tomato' && HeirloomFields.stage(level, 200, 101, 200) === 2);
    check('no crop is null and -1', HeirloomFields.crop(level, 200, 105, 200) === null && HeirloomFields.stage(level, 200, 105, 200) === -1);
    check('species lists all ' + HeirloomFields.species().size(), HeirloomFields.species().size() === 58 && HeirloomFields.species().contains('triticale'));
    const seed = HeirloomFields.setTraits(Item.of('heirloomfields:corn_seeds'), 5, 4, 3, 9);
    const traits = HeirloomFields.traits(seed); // the game's own stack this time
    check('setTraits and traits, kept within 1 to 5: ' + [traits[0], traits[1], traits[2], traits[3]], traits[0] === 5 && traits[1] === 4 && traits[2] === 3 && traits[3] === 5);
    check('grade', HeirloomFields.grade('heirloomfields:corn') === 1);
    check('a count is kept: ' + HeirloomFields.setTraits(Item.of('heirloomfields:corn_seeds', 3), 2, 2, 2, 2), HeirloomFields.setTraits(Item.of('heirloomfields:corn_seeds', 3), 2, 2, 2, 2).getCount() === 3);
    HeirloomFields.setSeason('winter');
    const winter = String(HeirloomFields.season(level));
    HeirloomFields.setSeason(null);
    check('setSeason and season: ' + winter, winter === 'winter' && HeirloomFields.season(level) === null);
    Utils.runCommand('setblock 200 101 200 air');
    Utils.runCommand('setblock 200 100 200 air');
  });
  if (load === 1) {
    // after the self test's harvests and milling, before its last bench is done
    Utils.runAfter(200, () => Utils.runCommand('modjs reload'));
  }
})();
